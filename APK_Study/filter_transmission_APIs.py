
import tqdm
import os
import re
import sys
from pathlib import Path
from typing import Set, List




def _load_word_list_nltk() -> Set[str]:
    """Use the NLTK word corpus (standard English word list). Returns None if NLTK is missing or incompatible with numpy/scipy; caller falls back to downloaded word list."""
    try:
        from nltk.corpus import words
        word_list = words.words()
    except LookupError:
        try:
            import nltk
            nltk.download("words", quiet=True)
            from nltk.corpus import words
            word_list = words.words()
        except Exception:
            return None
    except Exception:
        # ImportError (nltk not installed), ValueError (numpy/scipy binary mismatch), etc. fall back to downloaded word list
        return None
    return set(w.lower() for w in word_list)


def _load_word_list_download() -> Set[str]:
    """Download dwyl/english-words word list from GitHub and cache locally."""

    _WORDLIST_URL = "https://raw.githubusercontent.com/dwyl/english-words/master/words_alpha.txt"
    # Fallback word list URL (dwyl/english-words)
    _CACHE_DIR = Path(__file__).resolve().parent / "wordlist_cache"
    _CACHE_FILE = _CACHE_DIR / "words_alpha.txt"


    _CACHE_DIR.mkdir(parents=True, exist_ok=True)
    if _CACHE_FILE.exists():
        with open(_CACHE_FILE, "r", encoding="utf-8", errors="ignore") as f:
            return set(line.strip().lower() for line in f if line.strip())
    try:
        import urllib.request
        with urllib.request.urlopen(_WORDLIST_URL, timeout=30) as resp:
            data = resp.read().decode("utf-8", errors="ignore")
        with open(_CACHE_FILE, "w", encoding="utf-8") as f:
            f.write(data)
        return set(line.strip().lower() for line in data.splitlines() if line.strip())
    except Exception as e:
        raise RuntimeError(f"Failed to download word list {_WORDLIST_URL}: {e}") from e


def _load_word_list() -> Set[str]:
    """Prefer NLTK; otherwise download and cache word list from the network."""
    s = _load_word_list_nltk()
    if s is not None and len(s) > 0:
        return s
    return _load_word_list_download()


_WORDS: Set[str] = None


def _get_words() -> Set[str]:
    global _WORDS
    if _WORDS is None:
        _WORDS = _load_word_list()
    return _WORDS


def _split_camel_case(s: str) -> List[str]:
    """Split camelCase or PascalCase into tokens, e.g. getSuperclass -> ['get','Super','class']."""
    if not s:
        return []
    # Split before uppercase after lowercase/digit; keep capitalized chunks
    parts = re.findall(r"[A-Z]?[a-z]+|[A-Z]+(?=[A-Z][a-z]|\d|\W|$)|[0-9]+", s)
    return [p for p in parts if p]


def _tokens_from_method_name(method_name: str) -> List[str]:
    """Tokens from method name: split on $ (inner/synthetic), then camelCase per segment."""
    tokens = []
    for segment in method_name.replace("$", " ").split():
        tokens.extend(_split_camel_case(segment))
    return tokens


def is_readable_method_name(method_name: str, word_ratio_threshold: float = 0.5) -> bool:
    """
    Whether the method name looks like normal word-like naming.

    - Split camelCase (and $) into tokens; look up each lowercased token in the word list.
    - **Single-letter tokens (e.g. T, G, z, K) do not count as "valid words"** (single letters in the list would inflate the ratio and misclassify TVvkG, zLcK); only tokens with length>=2 in the list count.
    - If (valid token count / total token count) >= word_ratio_threshold, return True (readable), else False (obfuscated).
    - If there are no tokens, return False.
    """
    if not method_name or not method_name.strip():
        return False
    tokens = _tokens_from_method_name(method_name.strip())
    if not tokens:
        return False
    words_set = _get_words()
    lower_tokens = [t.lower() for t in tokens]
    # Only count tokens with length>=2 in the word list as valid (exclude single letters)
    valid = sum(1 for t in lower_tokens if len(t) >= 2 and t in words_set)
    ratio = valid / len(lower_tokens)
    return ratio >= word_ratio_threshold


def get_method_name_from_signature(signature_line: str) -> str:
    """
    Extract method name from a dm3 API signature line.
    Format: ClassName.methodName(params)returnType or ClassName.methodName$lambda-0(params)
    Rule: take from after the last . or $ to before the first (; if the segment still has $, take after the last $.
    The method name may follow . or $; do not treat $ and the rest as one token.
    """
    s = signature_line.strip()
    idx_paren = s.find("(")
    if idx_paren == -1:
        return s
    left = s[:idx_paren]
    # Between last . and ( (if no ., whole left segment)
    idx_dot = left.rfind(".")
    if idx_dot == -1:
        segment = left
    else:
        segment = left[idx_dot + 1 :].strip()
    # If segment contains $, method name is after the last $
    idx_dollar = segment.rfind("$")
    if idx_dollar != -1:
        segment = segment[idx_dollar + 1 :].strip()
    return segment






def _split_camel_case(s: str):
    """Split camelCase/PascalCase into tokens for word matching (avoid matching "if" to "notification")."""
    if not s:
        return []
    parts = re.findall(r"[A-Z]?[a-z]+|[A-Z]+(?=[A-Z][a-z]|\d|\W|$)|[0-9]+", s)
    return [p for p in parts if p]


def _tokens_from_method_name(method_name: str):
    """Split on $, then camelCase-split each segment."""
    tokens = []
    for segment in (method_name or "").replace("$", " ").split():
        tokens.extend(_split_camel_case(segment))
    return tokens




def is_method_name_for_send_to_server(method_name: str) -> bool:
    """
    Whether the method name is a candidate for sending data to an external server.
    1. Exclusions first: predicate/comparison/null/lookup-like → False.
    2. Then positives: exact match or any token in send keywords → True.
    3. Else → False. Do not exclude "get".
    """


# Exclusion: if any of the following apply, likely not sending data → False (get not excluded)
    _PREDICATE_OR_COMPARISON_TOKENS = frozenset({
        "if", "is", "has", "can", "should",
        "check", "validate", "assert",
        "equal", "equals", "compare",
        "size", "length", "count",
        "empty", "null",
        "contains", "match", "matches",
    })

    # Exclusion: config/inject/factory methods only build objects, do not send data
    _CONFIG_INJECT_FACTORY_TOKENS = frozenset({
        "configure", "inject", "provides", "provide", "create", "build", "builder",
    })

    # Exclusion: method names that clearly do not send (exact match, lower case)
    _NON_SEND_EXACT_METHODS = frozenset({
        # protobuf/codec internals
        "pushlimit", "pushscope", "pushvalue", "pushargs", "pushnodecontext", "pushscissors",
        "pushtracecontext", "pushad", "pushrun", "pushpositionof", "pushinteger",
        "_pushstring", "_pushnil", "pushvalidationresult",
        # URL/URI encode/decode
        "urlencode", "urlencoder", "urlformdecode", "geturlencodedstring",
        "escapeuri", "appenduri", "absurl", "mangleuri", "appenduriencoded",
        "tourlquerystring", "tourlsafemap", "toasseturi", "tofileurl", "asuri",
        "canonicalurl", "sanitizeurlvariablename", "extracturlprefix", "processimageurl",
        "generateurlstring", "apiurlwithpath", "urlfor", "forurl", "baseurl",
        "parserurquery", "geturlparameters", "updateauthorizationtokentourl",
        "targeterurlbyactivitykind", "extracttargeturl", "handleadurl",
        # HTTP callback/error handling
        "onreceivedhttperror", "onreceivedhttpauthrequest", "ignorehttperrors",
        "httpfailure", "httpclienterror", "onhttpfail", "handlebadrequestresponse",
        "calchttpmessagebytes", "synthesizehttpresponse",
        # HTTP response code/stream
        "httpurlconnectiongetresponsecode", "urlconnectiongetoutputstream", "urlconnectiongetinputstream",
        "httpurlconnectiondisconnect", "inputstreamfromconnection", "entityfromconnection",
        "readresponsebody", "parseresponsebody", "consumeresponsepayload",
        # connection state
        "getconnectiontype", "connectionclosed", "connectionopened", "connectionbecameidle",
        "onconnectionfailed", "findconnection", "openhealthyconnection",
        "informconnectionlistener", "unregisterconnectionreceiver", "havenetworkconnection",
        "closeconnection", "releaseconnectionhandle", "releaseconnectionmessagehandle",
        "resetprevconnectionid", "connectionnamefromnetworksubtype", "connectionreleased",
        "registerconnectioncallbacks", "addconnectioncreationlistener", "toauthconnectionhandler",
        "processrealtimeconnectionchanged", "mapconnectionchanged", "updateconnection",
        "startgoogleinstallreferrerconnection", "startinstallreferrerconnection", "reconnection",
        # local response/result handling
        "postresponse", "posterror", "getconnectionresult", "onpostexecute",
        "processserverresponse", "onserverresponse", "processservererrorcampaigns",
        "onappLaunchserversideinappsresponse", "storeserversideinapps",
        # WebView load (local render)
        "loadurl", "loaddatawithbaseurl", "loadcurrenturl", "loadpolicyurl", "loadurlinview",
        "webviewloaddatawithbaseurl", "safeloadurl", "loadurlstandard",
        # open browser locally (no direct send)
        "openurlinapp", "openurlview", "launchurl", "startactivityforurl", "launchactivitywithurl",
        "openurl", "openuri", "openexternalurl", "openintentbyuri", "handleuri",
        "startactivityforuri", "apphandleopenurl", "appwillopenurl",
        # local push handling
        "executepush", "handlepush", "handlepushpayload", "prepareandshowpush",
        "showpushnotification", "notifypushpermissionlisteners", "handlepushnotificationsinresponse",
        "getpushswitch", "getpushnotificationdata", "parsepushdata", "savepushtoken",
        "removepushmsg", "disablepush", "initpush", "registerpush", "addpush",
        "pushstatusruntimeerror", "pushcompletedforlibrary", "pushdevicetokenevent",
        "pushanonymouspeoplemessage", "pushwaitingpeoplerecord", "pusheventfromolap",
        "pushappsflyerevent", "recordstatsforpushnotificationlandingpage",
        "topushtokenregistrationstatus", "addnonmoengagepushlistener",
        "localyticswillshowpushnotification", "getpushstorygravityatindex",
        "parseconversationpushdata", "handlereceivedpushupdate",
        "_displaypushnotification", "processpushnotification", "processpushtoken",
        "passpushpayload", "decryptpush", "decryptpushrsa", "findctpushproviders",
        "getusepushlist", "updatepushnotificationids", "wouldpushpermissionpromptdisplay",
        "prehandlepushnotification", "logpushtoken", "onpushreceive", "onpushopen",
        "processpushclick", "logpushnotificationopened", "logpushnotificationactionclicked",
        "logpushstorypageclicked", "startactivityforpushmessage", "performpushintent",
        "startimageservice", "verifycustomerforpushdeeplink", "getpushdevicestatus",
        "mappushregistrationpending", "storepushtoken",
        # HTTP client/factory getters
        "gethttpclient", "getokhttpclient", "gethttpdatasourcefactory",
        "getsslsocketfactorybase", "newsslsocketfactory", "systemdefaultsslsocketfactory",
        "authhttps", "inithttpclient", "newhttpurlconnection", "gethttpsconn",
        "newdefaulthttpclient", "shutdownhttpclient", "getsslsocketfactory",
        # request/header handling
        "appendhttpheader", "addheaderstoconnection", "addadditionalhttpheaders",
        "addrequestheaders", "addrequestproperty", "writerequestheaders", "readhttp2headerslist",
        "writerequestbody", "addbody2req", "addbody", "writebody",
        "addrequestinterceptor", "addrequestfinishedlistener",
        "bodyencoded", "putstatuscodes", "retrievehttpresponse", "getrequestdateheader",
        "parsehttpversion", "getjsonresponsefromresponsebody",
        "addentitytorequestbase", "wraprequestentity", "convertrequestbody",
        "newbody", "appendedparamsrequest", "preparerequestparams", "getpostparams",
        "formatuploadbody", "_generatemessagebody", "mintsignedhttprequestinternal",
        # local payload handling
        "encryptpayload", "addpayloadtouri", "writepayloadtofile",
        "addfilterpropertiesfromPayload", "getpntypefrompayload", "getactionfrompayload",
        "fromfcmpayload", "addbasicpropertiestopayload", "handlePayloadnotificationaction",
        "getjwtpayloadhash", "recordpayload", "tobody", "getpayloadfromsystempropertyfilepath",
        "extractdeveloperdefinedpayload", "fillpayloadhash", "forwardanalyticsfortargetpayload",
        "verifypayload",
        # local task/queue
        "dispatchsubmit", "submitsilentreturningfuture", "submitlist",
        # URL handling
        "changebaseurl", "updatebaseurl", "generatefullurl", "generategeturl",
        "generatefilenameforurl", "extractparametersfromurl", "extracturlfromintent",
        "replaceurl", "rewriteurl", "appendauthorizationtokentourl",
        "overrideurl", "handleurl", "handleurlloading", "onurlloading",
        "findexternalappforurl", "addurltomap", "urlkey",
        "loadurlcentercropimage", "loadimageurlwitherror", "loadimageurlwithplaceholder",
        "loadbitmapfromurl", "renderurlinttoviewtask", "cachevideofromurl",
        "onurlfocuschange", "removeurlfocuschangelistener", "addurlconfiglistener",
        "recordurlparamshistogram", "handleloadurlfromstartsurface", "restoretabstateforurl",
        "maybepreconnecturlandsubresources", "maybepreconnecttoredirectendpoint",
        "coldstarturlfortype2", "parseredirectionurl", "addurlsource", "addurltomap",
        # connection object creation
        "newrequestqueue", "sendrequestEvent", "beforeexecuterequest",
        "newcall", "newasynchttprequest", "tohttprequest", "tohttpconnection",
        # Server config getters (no network send)
        "getgeofencesenabledfromserverconfig", "getserveradjustedunixTimestampmillis",
        "getinstallbegintimestampserverseconds", "startconnection",
        "switchserverconfiguration", "servercache", "resetserverconfiguration",
        "getpremiumschoolservertimestate", "storeservertimedelta", "updateservertime",
        "getservererrordelay", "obtainstagingserverinformation", "getendpoint",
        "getconfigendpoint", "getanswersendpoint", "getcloudspecifictokenendpoint",
        "getemidigioClientserver", "getsocketaddress",
        # Sign request (no network send)
        "signrequest",
        # score submit (Google Play Games local API)
        "submitscore",
        # URI validation
        "verifyuricomponent",
        # image load
        "loadurlcentercropimage", "loadimageurlwitherror", "loadimageurlwithplaceholder",
        # Local report (not network report)
        "reportsubmit", "reportclickurlresolvedevent",
        # local event handling
        "mapfeedbackvalues", "getonadfeedbacklistener", "propertiesforurl",
        # connection timeout
        "connecttimeout", "withsockettimeout",
        # local data handling
        "handleinsertUri", "replaceoutputuri", "copyuridatato", "capturefilepathtouri",
        # error handling
        "onmalformedurlexception", "errorwithurl", "failurlhandling",
        # HTTP response handling (no network send)
        "handlesendqueueresponse", "handlesendqueueresponseerror", "fromhttpconnection",
        "readresponsefromurlconnection", "handlehttpresponse", "gettokenresultfromhttpresponse",
        "readbody", "obtainrequestdata", "encoderequestdata",
        # Data-structure push (not network)
        "pushheaderslater", "pushrequestlater", "pushdatalater", "pushnesting",
        "pushviewcontroller", "pushactivity", "pushtrace", "pushlocal",
        # Retrofit converters (no network send)
        "responsebodyconverter", "nextresponsebodyconverter", "requestbodyconverter",
        # local download task state
        "postonerror", "postonremove", "postonfinish", "postrunnable",
        # Connection listener/state (no network send)
        "addconnectionhandler", "callconnectionauthenticatedlistener", "setupongoingconnectiontimer",
        "initconnection", "configconnectionforpost", "resetnextinetsocketaddress",
        "maybereleaseconnection", "disconnecturlconnection", "closestreamsandconnection",
        "obtainrxbleconnection", "initrttconnection", "processstartrealTimeconnection",
        # local payload handling(supplement)
        "decodepayload", "verifydeveloperpayload", "trackingpayload", "logpayload",
        "parsefeedbackmessagedata",
        # local push handling(supplement)
        "savepushpayloadinpref", "_converttopushcampaign", "handlecarouselpushopen",
        "jsontozhichipushmessage", "getjpushsdkname", "schedulepushnotificationviewedqueueflush",
        "queuepushnotificationviewedeventtodb", "updatepushidandpushinstanceid",
        "forcepushdevicetoken", "addpushtype", "tryhandlepushnotificationatpaths",
        "logrichpushattachmentfailed",
        # URL handling(supplement)
        "tourl", "massageuri", "generateuri", "appendurlparam", "composeurlmobile",
        "truncateurlscheme", "areaurl", "populateurl", "removeUrlcredentials",
        "getimsurlfor", "geturlcreatorfrom", "getdynamicpackurlarray", "mstringtourl",
        "appendpathtourlurl", "syngetgrsurl", "ayncgetgrsurl", "generatescreentraceurl",
        "generatesingleusessourl", "maylaunchurl", "loadurlexternal", "jumpurl",
        "downloadurl", "clickurl", "launchfallbacksupporturi", "broadcasturi",
        "paruri", "writebitmaptouri", "pointmaskuri", "recognizefilenamebyuri",
        "nativeprocessintenturiquery", "dispatchpersonalschemeurl",
        "getloadurlparamsforopeningmhtmlfileorcontent", "trytorestoreTABstateforurl",
        # Server config/state (supplement)
        "initsystemserveroaid", "initoaidserverandgetoaid", "parseserverdate",
        "evaluateonapplaunchedserverside", "openserveroptions", "processreferrerdatafromv3server",
        "fetchfavoritefromserver", "storeserversideinappsmetadata", "adddnsmappingservers",
        # Request handling (no network send)
        "onpreparerequest", "generaterequest", "wraprequestbody", "addnextrequestheaders",
        "configconnection", "resetrequestaftererror", "handlesendexception",
        "doesbodycontainapplaunchedorfetchevents", "internaltagrequest",
        # Local events/logging
        "recordevent", "recordeventasync", "starttrack", "endEvent", "entermodule", "exitmodule",
        "viewactivating",
        # image load(supplement)
        "loadurlfornotice", "loadimagefromurl", "savehttpresource",
        # Local feedback handling
        "showfeedbackbottomsheetv2", "askrateandfeedbacknextsession", "addmessagetofeedbackqueue",
        "addtonetofeedbackqueue",
        # Other local operations
        "processbeaconfromscan", "handlestopRequest", "getlocalsocketaddress",
        "updatepushidandpushinstanceid", "addtorequestqueue",
        # URL build/extract/transform(added)
        "composeurlbyversionwithparams", "composeurlwithparams", "composerequesturl",
        "generateinviteurl", "generatecontenturl", "generatefullurl", "generategeturl",
        "generateurlstringforget", "generateurlstring", "generaterequesturl",
        "extractredirectionurl", "extracturlfrompayload", "extracturlfromresponse",
        "fromurl", "tourl", "fromuri", "touri", "touristring",
        "filterurl", "sanitiseurl", "sanitizeurl", "handleurl", "handleurlloading",
        "launchurl", "launchbrowserurl", "launchurlwithsession", "openurlinbrowser",
        "openurlview", "openexternalurl", "openurlinbrowserintent",
        "loadurlinbrowser", "loadurlintoview", "loadurlinview",
        "updateurl", "changeurl", "clearasseturl", "clearurl", "reseturl",
        "getendpoint", "getserviceendpoint", "getconfigendpoint", "getapiendpoint",
        "getbaseurl", "getfullurl", "getrequesturl", "getredirecturl",
        "baseurlfallbacksafe", "baseurlfor", "baseurlwith",
        "urlupdated", "urloperationsucceeded", "urlfocuschange", "finishurlfocuschange",
        "serialiserequesturl", "serializerequesturl",
        "processurl", "processurlmacro", "processurltemplate",
        "rewriteurl", "replaceurl", "appendurlparam", "appendurlparams",
        "infercontenttypeforuriandmimetype", "infermimetypefromurl",
        # Push token/register/handle(added)
        "registerpushtoken", "savepushtoken", "storepushtoken", "updatepushtoken",
        "getpushtoken", "fetchpushtoken", "syncpushtoken",
        "processpushnotification", "handlepushnotification", "handlepushpayload",
        "logpushopen", "logpushreceived", "logpushregistration", "logpushclicked",
        "logpushmessagedisplayed", "logpushcontrolgroupreceived",
        "initpushservice", "enablepushnotifications", "disablepushnotifications",
        "registertokenforpushnotification", "registerforpush", "internalregisterforpush",
        "waitforonnewpushtokenevent", "syncassemblefcmpushtoken",
        "pushclicked", "pushreceived", "pushopened",
        "startpushservice", "cancelpush", "receivedpushexecute",
        "populatepushstorypage", "storepushcampaign", "fetchcampaignpayload",
        "onnotificationclickedpayloadreceived", "processpayload", "receiverpayload",
        # headers/params setup(added)
        "putall", "putlongfield", "putpath", "putstatuscodes",
        "appendrequestheaders", "addheaderstoconnection", "addrequestheaders",
        "fromhttpresponse", "tohttpheaders",
        # request body setup(added)
        "attachpostparameters", "addpostparameters", "setpostparameters",
        "generatebodyfromparams", "convertrequestbody", "wraprequestbody",
        # AspectJ generated methods(added)
        "recordevent_aroundbody32", "recordeventasync_aroundbody26",
        "exitmodule_aroundbody20", "entermodule_aroundbody18",
        "viewactivating_aroundbody22", "starttrack_aroundbody14",
        "endevent_aroundbody6",
        # Connection create/state(added)
        "startconnection", "establishconnection", "initconnection",
        "tryconnection", "testconnection", "startconnectiononmainthread",
        "startconnectionsync", "addconnectionlistener", "removeconnectionhandler",
        "registerconnectionreceiver", "unregisterconnectionreceiver",
        "closeconnectionduetowronghandshake", "sensitiveoperationoverinsecureconnection",
        "saveconnectiontoken", "saveconnectionprofiles",
        "turnoncelluarconnection", "turnoffcellularconnection", "clearcelluarconnection",
        # Local task queue(added)
        "submitsilentreturningfuture", "submitlist", "dispatchsubmit",
        "loadanddisplayimagetasksubmit",
        # Parser/data structures(added)
        "pushback", "pushnesting", "pushresetlater",
        "pushandreturnresult", "pushtoqueue",
        # Browser/WebView(added)
        "gotogearurl", "launchfallbacksupporturi", "executeNativeactionfromurl",
        "maylaunchurl", "maybepreconnecturlandsubresources",
        "maybeprefetchdnsforurlinbackground", "starturilookupbysafebrowsingapi",
        # Local events/callbacks(added)
        "emiturlclickevent", "onurlloading", "onurlfocuschange",
        "oninvaliduri", "urloperationsucceeded", "urlupdated",
        "requestabouttobsent", "requestharvestablle",
        "onpreparerequest", "beforeexecuterequest", "resetrequestaftererror",
        "dowithrequest", "requestfor",
        # Server config getters (added)
        "getsocketaddress", "getlocalsocketaddress", "getconnectipaddress",
        "updateserverid", "parseserverdate", "storeservertimedelta",
        "onserverinfoupdate", "switchserverconfiguration",
        "obtainstagingserverinformation", "startserver",
        # Payload handling(added)
        "collectandsavepayload", "verifydeveloperpayload", "initwithpayload",
        "extractjwtbody", "readstringbody", "getjwtpayloadhash",
        # image load(added)
        "gethttpbitmap", "fetchbitmapfromurlasync", "loadninepatchfrom",
        "downloaduriasstring", "downloadurltostring",
        # DNS resolution(added)
        "getpdnsdata", "customlocaldns", "adddnsmappingservers",
        # diagnostics/debug trace(added)
        "trackhttprequestperformed", "trackingpayload",
        # cookie/auth(added)
        "loadforrequest", "javaneticookiejar",
        # Other local operations(added)
        "expiryforurl", "savefileurl", "saveurlexpirytostore",
        "querysiteblockurl", "pointofsaleforidorfallbacktoUrllookup",
        "getpatchTypequeryParam", "extractqueryparamsfromurl",
        "convertreporturl", "tohttpsstring",
        "initbodydata", "jsonarraytouriarray", "optuuri",
        "newandroidappuri", "generatecontenturi",
        "commonpost", "commonrequest",
        # Added: save/extract URL(added)
        "savenotificationurl", "savebaseurl", "saveurl", "saveurltofile",
        "extractscreenidfromurl", "extractidfromurl", "extractdatafromurl",
        # Added: create connection object(added)
        "makeconnection", "setupconnection", "prepareconnection", "openconnection",
        "newconnection", "createconnection", "initializeconnection",
        # Added: path/string to URI(added)
        "filepathtouri", "string2uri", "stringtouri", "todeeplinkuri",
        "pathtouri", "filetouri", "contenttouri",
        # Added: URL compare(added)
        "nosubscriptionurlsameas", "paymenturlsameas", "genericloggedinurlsameas",
        "androidloggedinurlsameas", "urlsameas", "urlequals",
        # Added: show Toast/UI(added)
        "pushcameraidtoast", "showtoast", "displaytoast",
        # Added: create trigger(added)
        "contenturitrigger", "createtrigger", "scheduletrigger",
        # Added: parse response/request(added)
        "parseresponsebodyorgetdefault", "parserequestdata", "parseresponse",
        "parseresponsejson", "parserequestjson",
        # Added: URI encode(added)
        "escapeuripath", "escapeuripathwithoutreserved", "encodeuripath",
        "decodeuripath", "escapeuriquery",
        # Added: session management(added)
        "gethttpsession", "newhttpsession", "createhttpsession",
        "getsession", "createsession",
        # Added: receive/handle/click push(added)
        "receivepush", "processpush", "clickpush", "onpushclick",
        "handlepushclick", "processpushclick", "receivepushnotification",
        # Added: add request monitor(added)
        "addhttprequest", "addxmlhttprequest", "addrequest",
        "loghttprequest", "recordhttp", "recordhttprequest",
        # Added: add URL params(added)
        "addurlquery", "addparamtourl", "appendparamtourl",
        "addurlparameter", "appendurlparameter",
        # Added: update local token(added)
        "updateserveruninstalltoken", "updateuninstalltoken", "updatetoken",
        # Added: prompt permission(added)
        "promptpushpermission", "requestpushpermission", "askpushpermission",
        # Added: handle URI(added)
        "handleinserturi", "handlequeryuri", "handleuri",
        "processinserturi", "processqueryuri",
        # Added: convert request object(added)
        "towebrequest", "tookhttprequest", "tohttprequest",
        "convertrequest", "transformrequest",
        # Added: local state callbacks(added)
        "postwaiting", "postonstart", "postonstop", "postonpause",
        "postonresume", "postoncomplete",
        # Added: translate handshake(added)
        "translatehandshakehttp", "translatehandshakehttpclient",
        "translatehandshake", "parsehandshake",
        # Added: unregister push(added)
        "unregisterforpushnotifications", "unregisterpush", "disablepush",
        # Added: load image into view(added)
        "loadimageurlintoremoteview", "loadurlintoimageview",
        "loadimageintoimageview", "loadbitmapintoimageview",
        # Added: get settings data(added)
        "gethttpsettingdata", "getsettingdata", "loadsettingdata",
        # Added: local message pass-through(added)
        "transmitmessage", "passmessage", "forwardmessage",
        # Added: copy/handle URL(added)
        "copyurl", "handleschemeurl", "processschemeurl",
        # Added: get callback(added)
        "gethttpcallback", "getcallback", "createcallback",
        # Added: fix SSL(added)
        "fixsslsocketprotocols", "fixssl", "configuressl",
        # Added: download URL content(added)
        "downloadurl2string", "downloadurltostring", "downloadurlcontent",
        # Added: URL load callback(added)
        "onoverrideurlloading", "shouldoverrideurlloading", "onurlloading",
        # Added: intercept URL(added)
        "intercepturl", "interceptrequest", "intercepturlloading",
        # Added: init URL(added)
        "initurlstring", "initializeurl", "setupurl",
        # Added: retry settings(added)
        "retryonconnectionfailurekeep", "retryonconnectionfailure",
        "setretryonconnectionfailure",
        # Added: get server info(added)
        "obtainserverinformation", "getserverinformation", "fetchserverinfo",
        # Added: load/open URL(added)
        "callloadurl", "showmopubbrowserforurl", "openbrowserforurl",
        # Added: get UI colors(added)
        "geturlbarsecondarytextcolor", "geturlbarprimarytextcolor",
        "geturlbarcolor", "gettextcolor",
        # Added: strip response body(added)
        "stripbody", "removebody", "clearbody",
        # Added: truncate URL(added)
        "truncateurl", "shortenurl", "trimurl",
        # Added: filter URI(added)
        "filteruri", "filterurl", "validateuri",
        # Added: App OkHttp(added)
        "applyokhttp", "configureokhttp", "setupokhttp",
        # Added: init service(added)
        "initwithhttpservice", "initializehttpservice", "setuphttpservice",
        # Added: set entity(added)
        "httpentity", "setentity", "createentity",
        # Added: log request(added)
        "logrequest", "loghttp", "recordrequest",
        # Added: patch file(added)
        "patchregioninfofile", "patchfile", "updatefile",
        # Added: build request body(added)
        "constructbody", "buildrequest body", "createbody",
        # Added: save endpoint(added)
        "savesisendpoint", "saveendpoint", "storeendpoint",
        # Added: update connection info(added)
        "updatewithconnectioninfo", "updateconnectioninfo", "setconnectioninfo",
        # Added: create request body(added)
        "newrequestbody", "createrequestbody", "buildrequestbody",
        # Added: track push delivery(added)
        "trackdeliveredpush", "trackpushdelivered", "logpushdelivered",
        # Added: get error message(added)
        "gethttpexceptionsmsg", "gethttperrormsg", "geterrormessage",
        # Added: URL launch callback(added)
        "nativeonlaunchedbyurl", "onlaunchedbyurl", "handlelaunchurl",
        # Added: push Activity(added)
        "pushactivityinapp", "pushactivity", "startpushactivity",
        # Added: set throttle(added)
        "setratingthrottlelength", "setthrottlelength", "configurethrottle",
        # Added: add URL listener(added)
        "addurlandcode", "addurltextchangelistener", "addurllistener",
        # Added: show push(added)
        "localyticswillshowplacespushnotification", "willshowpushnotification",
        "showplacespushnotification",
        # Added: create request object(added)
        "newrequest", "createrequest", "buildrequest",
        # Added: fill payload(added)
        "fillpayload", "populatepayload", "setpayload",
        # Added: convert URI(added)
        "transformuri", "converturi", "processuri",
        # Added: init client(added)
        "initrequesthttpclient", "initializehttpclient", "setuphttpclient",
        # Added: permission status change(added)
        "didpushpermissionstatuschange", "onpermissionstatuschange",
        "checkpermissionstatus",
        # Added: find URI(added)
        "findurisource", "finduri", "locateuri",
        # Added: from connection setup(added)
        "setupfromconnection", "initfromconnection", "loadfromconnection",
        # Added: compute theme(added)
        "computeembeddedfeedbackcreativeoptionstheming", "computetheming",
        "applytheming",
        # Added: try connect(added)
        "tryconnecturl", "tryconnect", "attemptconnection",
        # Added: push click(added)
        "onpushclicked", "handlepushclicked", "processpushclicked",
        # Added: connect socket(added)
        "connectsocket", "opensocket", "createsocket",
        # Added: proxy listener(added)
        "proxyhttpapilistener4eventreport", "proxylistener", "wraplistener",
        # Added: get request object(added)
        "getrequest", "fetchrequest", "obtainrequest",
        # Added: update avatar(added)
        "patchavatar", "updateavatar", "uploadavatar",
        # Added: HTTP result handling(added)
        "httpresult", "handlehttpresult", "processhttpresult",
        # Added: get params(added)
        "getpostparamswithoutlanguage", "getpostparams", "getrequestparams",
        "gethashmapurlparams", "geturlparams",
        # Added: score submit (local)(added)
        "submit", "submitscore", "submitlocalscore",
        # Added: Other local operations(added)
        "toapihosturl", "listenerforbluetoothconnectionchanges",
        "merchantprivacypolicyuri", "contenturitype", "getsourceuritype",
        "computestarturlforgetshareTarget", "requestconnect",
        "serializetourlconnection", "notifyhandleopenurl",
        "onpostmessage", "validateopenurlclicked", "symbolnamespaceuri",
        "addpatchfile", "punyurl", "evalbody", "getrequest",
        "gethttpagent", "dostartdownloadwithfullurl", "recordhomeitemclickfeedback",
        "prioritizepushnotificationactions", "stoppushstreaminner",
        "schedulelocalpush", "getninepatchdrawable", "convertfromurlsafe",
        "addhttpinterceptor", "redacturlqueryparams", "generatesavebody",
        "sendnetworksuccessdiagnosticevent", "gethttpsettingdata",
        "executepushregistrationtask", "sysgetcfgsformshadowserver",
        "submitrefreshtask", "commitbyh5urlsuccess", "passpushtoken",
        "fetchcampaignspayload", "fetchtestcampaignpayload", "gethttpprovider",
        "removeconnectionlistener", "readpreconversationwithserverid",
        "getstringforhttpmethod", "savefilefromresponsebody",
        "retryonconnectionfailurekeep", "sendnetworkmetric",
        "insertfeedback", "notifylistenerforpushimpressionsenttoserver",
        "savetodiskfromurl", "generateinternalcontenturi",
        "openurlwithextra", "generatecustomtraceurl", "analysisurl",
        "prepareconnection", "monimoserverscreen", "registercustompushrendercallback",
        "generateRequestbody", "runhttporcorethread", "onshowlinepush",
        "addlifeobserver", "notifynonmoengagepush", "proxyHttpapilistener4eventreport",
        "patchtypesfromstringlist", "senddisconnecterror", "sysaddshadowserverlistener",
        "trackdeliveredpush", "nativeonlaunchedbyurl", "pushactivityinapp",
        "setratingthrottlelength", "addurlandcode", "fillpayload",
        "initrequesthttpclient", "didpushpermissionstatuschange", "findurisource",
        "setupfromconnection", "computeembeddedfeedbackcreativeoptionstheming",
        "tryconnecturl", "onpushclicked", "connectsocket", "gethashmapurlparams",
        # Added: URL/URI convert/handle(local)
        "stringtourl", "urltostring", "converttouri", "converttourl",
        "fornonurltext", "updateforurl", "trytorestoreTABstateforurl",
        "urischemespecified", "escapeuriuserinfo", "replayurl",
        "handletrackurl", "handleshorturl", "splitUrlwithzoom",
        "assembleurl", "adjusturl", "urlwithextrapathbyactivitykind",
        "maybeprocessprotocolneutralurl", "evalurlpattern",
        "articleviewmodelfromurl", "pointofsaleforidorfallbacktourllookup",
        "urifor", "uriforkey", "namespaceuri", "posnamespaceuri",
        "tocustomtaburibundle", "contenturitype", "contenturibymediatype",
        "ensurepublicuri", "adduri", "removeuri", "analyzeuri",
        "getfrommediauripfd", "locateandlaunchforuri", "grantreaduripermission",
        # Added: get/read ops(no network send)
        "gethttphost", "geurltype", "getfeedback", "getbyhttpname",
        "gethttpconfiguration", "geturlbarhintTextcolor", "gettemplateurlservice",
        "getjwttokenandurlwhiteliststate", "getimagefromnethtp",
        "getauthurlfromtwitter", "getsubmitfaqtypelist", "getapiurlbyname",
        # Added: connection create/manage(no network send)
        "initconnectionclient", "addconnection", "obtaingetconnection",
        "newhttpconnection", "connectioncreator", "addconnectexception",
        "onconnectionfailure", "closeconnection", "addconnectioninfo",
        "mbl_session_close_connection",
        # Added: HTTP header/param setup(no network send)
        "addglobalheaderstorequest", "writepostparam", "addserveridparameter",
        # Added: local push handling(no network send)
        "onnetmerapushmessagereceived", "unregisterpushtoken",
        "processpushnotificationviewedevent", "subscribetopushnotificationevents",
        "savecurrentpushpermissionstatus", "storepushnotificationid",
        "_handlepush", "executepushaction", "selectpushservicehandler",
        "preparepushtoken", "showpushfrominapp", "processsilentpush",
        "trackpushnotificationeventfromintent", "pushurl", "log_push",
        # Added: WebView/browser load(local render)
        "tryhandleurlload", "onopenurl", "launchuri", "processclickurlinwebview",
        "loadadurl", "showdefaultcontentinfourl", "webkitwebviewloaddatawithbaseurl",
        "webkitwebviewloadurl", "executenativeactionfromurl",
        # Added: Body/local payload handling
        "processbody", "maptcfconsentpayload", "payloadwithevent",
        "generatebodywithlocal", "makeunitymsgbody", "errorbody",
        "generateokhttpbody", "generateokhttpprotobufbody", "cachepayload",
        # Added: callbacks/listeners(no network send)
        "updaterequest", "addhttpreq", "tagrequest",
        # Added: download ops(no network send)
        "okhttpcallfiledownload", "requestdownloadfile", "urldownloadtofile",
        # Added: Other local operations
        "applyuserwritetoservercache", "retrievesoundresourceuri",
        "writecontenturitriggertobundle", "readopenurl", "permitsrequestbody",
        "networkrequest", "writerequest", "sendresponse", "startrequest",
        "updatelocalurl", "writecontenturi", "serversuccess", "updateserverlater",
        "updatehttpdomainfromsetting", "mediaplaybyurl",
        "convertrequestmethod", "inittrackhttpclient", "loadfailurl",
        "pingmyserver", "reloadjsfromserver", "commonpatch",
        "getpatchtypequeryparam", "handlejoinwaitlisthttpfailture",
        "computesignerbyuri", "readconnectionresponse", "getrequestcookiestring",
        "parsenioserverdns", "fetchauthtokenfromserver", "_senddisconnecterror",
        "fetchurl", "fetchurlraw", "urloperationcanceled",
        "processreferrerurl", "inithttprequestbundle", "generaterequestsignature",
        "deleteoldtransactions", "processclickhttpclient",
        "loggedinurlsameas", "requestapi", "toposturl",
        "submitleaderboard", "logapisubmiterror", "getseparatedsubmitbutton",
        "setupbaseurl", "setupoptionserver", "paywallwillopenurl",
        "onmerchanturlfinished", "onredirecturl", "makeeventuploadpostrequest",
        "fireurl", "getjsonfromurlbyktor", "loadurlresponse",
        "httprequestobject", "requesttrackurl", "requestwithurl",
        "listconfigswithhttpinfo", "newFixedendpoint",
        # Added: endpoint creation(no network send)
        "newfixedendpoint", "withendpoint", "addregionendpoint",
        # Added: Data-structure push (no network send)
        "lifecyclestatewatcher_push", "citactivity_push", "stack_push",
        # Added: Jetty server-side methods(not client send)
        "httpfields_put", "httpgenerator_sendresponse",
        "httpconnection_startrequest", "socketconnector_newhttpconnection",
        # Added: URL/URI handling(local)
        "geturiindices", "urlstringwithoutqueryparameters", "parserurquery", "joinurl",
        "geturlrewriter", "getrequestedurl", "getshareurl", "getshareurlfromshareinfo",
        "getfullurl", "getbaseurl", "getredirecturl", "getrequesturl", "getapiurl",
        "urlwithpath", "urlwithparams", "urlwithquery", "urlwithscheme",
        "buildurl", "builduri", "buildrequesturl", "buildapiurl",
        # Added: local get/read/invoke
        "invokehttpgetrequest", "readmessagewithserverid", "okhttpexecute",
        "getconnectioninfo", "getconnectionstate", "getconnectionstatus",
        "readconnectionresponse", "readhttpresponse", "readresponsebody",
        # Added: connection create/manage(local)
        "sameconnection", "connectfailed", "processstartrealtimeconnection",
        "createconnection", "openconnection", "closeconnection", "resetconnection",
        "initconnection", "setupconnection", "prepareconnection",
        # Added: HTTP header/param/config(local)
        "setuprequestproperties", "convertpostdatatobytes", "putmethod",
        "addheader", "addheaders", "setheader", "setheaders",
        "addparam", "addparams", "setparam", "setparams",
        "addqueryparam", "addqueryparams", "setqueryparam", "setqueryparams",
        # Added: local body/payload
        "requestbody", "withnkpayload", "initpayloaddata", "storepayload",
        "createbody", "createpayload", "buildpayload", "buildbody",
        "parsebody", "parsepayload", "decodebody", "decodepayload",
        # Added: local push handling
        "trackjpushopenactivity", "registerforpushnotifications", "updatepushnotificationtoken",
        "handlepushnotification", "processpushnotification", "showpushnotification",
        "parsepushpayload", "decodepushpayload", "savepushtoken", "storepushtoken",
        # Added: WebView/browser load(local render)
        "openurlinchrometab", "handleurlfromwebview", "onoverrideurl",
        "loadurlinwebview", "loadurlinchrometab", "loadurlinbrowser",
        "openurlinbrowser", "openurlinwebview", "openurlinapp",
        # Added: local queue ops
        "filedownloadmessagestation_enqueue", "enqueuedownload", "enqueuetask",
        "enqueuejob", "enqueuework", "enqueuemessage", "enqueueaction",
        # Added: Other local operations
        "recordwebpushmetrics", "wrapserverexception", "writetosocket", "bindtosocket",
        "startbeacon", "stopbeacon", "initbeacon", "configurebeacon",
        "loghttp", "loghttprequest", "loghttpresponse", "loghttperror",
        # Added: local DNS management
        "httpdnsmanager", "addalldns", "removedns", "cleardns", "resetdns",
        "getdnsserver", "setdnsserver", "configuredns", "initdns",
        # Added: Stetho local debug
        "stethoserver", "stethoinspector", "stethoinitializer",
        # Added: Chromium browser internals
        "omniboxresourceprovider", "urlbarcoordinator", "chromeactivity",
        # Added: Flutter navigation
        "pushnamedandremoveuntil", "pushnamed", "pushreplacement", "pushreplacementnamed",
        # Added: CIT navigation
        "citpreviewitactivity_push", "screennavigation_push",
        # Added: specific patterns in accessor methods
        "access$transferlogstoserver", "access$generaterequest", "access$sendrequest",
        # Added: URL/URI string handling(local)
        "extracturl", "patchurl", "urlstring", "splitUrlwithzoom", "spliturlwithzoom",
        "appendpathtourl", "appendpathandquerytourl", "computebaseurl", "geturlparamsfromrequest",
        "nextweightedurl", "ensurehttps", "productweburl", "converttourlsafe",
        "dimelobase64urlwithdata", "extractjwtpayload", "makehttpuseragent",
        "replaceauthorizationtokentourl", "addcommonparamsforcdnmultiversionurl",
        "determineconfigendpoint", "addimageurltomap", "updatemediawithlocalurl",
        "basurl", "baseuri", "geturlfile", "computestarturlforgetshareTarget",
        "maybegetoverrideurl", "geturlredirectresolverfrom",
        # Added: local push handling(not network send)
        "initpushservices", "syncpushenabledtowearable", "registerappboypushmessages",
        "launchforpushnotificationpermission", "navigatetopushnotificationscreen",
        "onpushdismiss", "parseintentnotificationandpushit", "waitforpushtoken",
        "access$pushnotification", "realmset$pushnotificationid", "pushtasktodownloader",
        "inapppreviewpushuuid", "updatepushstate", "notifypush", "toauthpushtokentype",
        "passpushinfo", "registercustompushrerendercallback", "registerpushnotificationcallback",
        "registpush", "doespushnotificationidexist", "fetchpushnotificationid",
        # Added: config/setup methods(local)
        "setratingthrottlelength", "configconnectionforget", "withconnectiontimeout",
        "saveopenweb urlconfigurations", "saveopenweburlconfigurations", "registerserveridcallback",
        "cachehttpclient", "postexecute", "consumeserverprocesscallback",
        "changetohttpresponse", "applyserveroverwrite", "updateservercache",
        "readpayload", "getapachehttpresponsecontenttype", "readconversationwithserverid",
        "access$preparetelemetrypayload", "arerequestparametersvalid", "gethttptoken",
        "releaseconnectionmessageeventhandle", "recordhttptelemetryeventend",
        "recordhttptelemetryeventstart", "fromredirecturi", "getfetchurlerrorreasonid",
        "initializeuri", "jsontozhichipushmsg", "obtaingetrequest", "getrequestid",
        # Added: Data-structure push (not network)
        "page_push", "identityobjectintmap_push", "simpleintdeque_push", "multimap_put",
        "llist_push", "makebody",
        # Added: UI/navigation methods(local)
        "handlenojumpurl", "handleoverrideurlcommon", "nativehandleuri",
        "helpandfeedbackbasetohelpcenteexpedia", "convertfisdeeplinkouri",
        "openactivitywithuri", "openactivityforresultwithuri", "onurlopen",
        "urloperationfailed", "handleintentUri", "handleintenturi", "handlestopRequest",
        "handlestopRequest", "loadurlorprecached", "onoverrideurlloadingwithheaders",
        "handletjvideourl", "handleactionuri", "onstoreurl", "openbrowserurl",
        "processdeeplinkurl", "maybehandleurlintent", "processurlviewintent",
        "willexposefileuri",
        # Added: response/body handling (no send)
        "openresponsebody", "peekbody", "commonasresponsebody", "convertpostparams",
        "includeauthorityinrequestline", "requestpath", "tookhttpprotorequest",
        "tohttpresponse", "-$$nest$fputmbody", "generatebodywithoutlocal",
        # Added: Other local operations
        "enablelogurl", "logurl", "handleapplaunchserverside",
        "serverselectbottomsheet", "ninepatchimageview", "merchantuseragreementuri",
        "-$$nest$fgetmconnectiontimeoutoverride", "writedocumenturi",
        "displayimageuri", "savetakepicturetempuri", "deletedir",
        "getfeedbacktokenfromprefs", "maybeschedulepingservertask",
        "-$$nest$fgetprovidesokhttpclientprovider",
        # Added: Dagger/Nest methods (DI, no data send)
        "-$$nest$fgetprovidesokhttpclientprovider", "-$$nest$fgetmconnectiontimeoutoverride",
        "-$$nest$fputmbody", "-$$nest$fputlastknownurl", "-$$nest$mparseadexperienceurl",
        "-$$nest$mparsecommandurl", "-$$nest$monjsbundleloadedfromserver",
        # Added: config/setup methods (local) - supplement
        "upgradeserverversion", "parseserverfromxml", "evaluateservertiming",
        "handlestopRequest", "handlestopRequest", "compressbody",
        # Added: local push handling - supplement
        "trackpushfullscreenshow", "trackpushfullscreenShown",
        # Added: UI/navigation methods - supplement
        "helpandfeedbackbasetohelpcenteexpedia", "helpandfeedbackbasetohelpCenterexpedia",
        "onquerytextsubmit", "serverselectbottomsheet",
        # Added: body/response handling - supplement
        "writepost", "compressbody",
        # Added: parsing methods - supplement
        "parseadexperienceurl", "parsecommandurl", "dnsquerycallback",
    })

    # exact whole method name match (case-insensitive) → candidate for send to server
    _SEND_EXACT_MATCH = frozenset({
        "newcall", "enqueue", "post", "send", "upload", "connect",
        "report", "track", "submit", "getWeather", "saveBookmark", "setAcceptThirdPartyCookies"
    })

    # token keywords: any token hit → send/network semantics (lowercase)
    _SEND_KEYWORD_TOKENS = frozenset({
        "http", "https", "url", "uri", "request", "endpoint",
        "connect", "connection", "socket", "dns", "post", "put", "delete", "patch",
        "send", "push", "submit",  "transmit", "payload", "body", "feedback", "beacon", "server",
    })


    if not method_name or not method_name.strip():
        return False
    name = method_name.strip()
    name_lower = name.lower()
    tokens = _tokens_from_method_name(name)
    lower_tokens = [t.lower() for t in tokens]

    # exclude: Kotlin/Java compiler-generated accessors(e.g. access$preparePushToken)
    if name.startswith("access$"):
        return False

    # exclude: method names that clearly do not send
    if name_lower in _NON_SEND_EXACT_METHODS:
        return False

    # methods with typical setter token "set"(e.g. setUrl/setRequestId); treat as non-send API
    if "set" in lower_tokens:
        return False

    # exclude: config/inject/factory methods(e.g. configureOkHttpClient, injectOkHttpClient, providesOkHttpClient)
    for t in lower_tokens:
        if t in _CONFIG_INJECT_FACTORY_TOKENS:
            return False

    # exclude: any token is predicate/comparison-like
    for t in lower_tokens:
        if t in _PREDICATE_OR_COMPARISON_TOKENS:
            return False
    if lower_tokens and lower_tokens[-1] == "if":
        return False
    if "indexof" in name_lower:
        return False

    # positive: exact match
    if name_lower in _SEND_EXACT_MATCH:
        return True

    # positive: any token in send keywords
    for t in lower_tokens:
        if t in _SEND_KEYWORD_TOKENS:
            return True

    return False


def is_API_send_data_to_server(API_signature: str) -> bool:


    _HTTP_NAME_KEYWORDS = (
        "http",
        "httpclient",
        "httprequest",
        "okhttp",
        "retrofit",
        "volley",
        "httpurlconnection",
        "httpsurlconnection",
        "urlconnection",
        "org.apache.http",
    )
    # Dagger-generated class suffixes; DI helpers only, no actual send
    _DAGGER_CLASS_SUFFIXES = (
        "_MembersInjector",
        "_Factory",
        "_Impl",
    )
    # class names ending with these are usually factory/DI
    _CLASS_NAME_EXCLUDE_ENDINGS = (
        "Factory",
        "Builder", 
        "Module",
    )
    # local data source/storage class keywords
    _LOCAL_CLASS_KEYWORDS = (
        "LocalDataSource",
        "LocalSource",
        "Cache",
        "CloseGuard",
    )
    # classes containing these keywords are usually local ops
    _LOCAL_OPERATION_CLASS_KEYWORDS = (
        "URLContainer",
        "UrlContainer", 
        "ConnectionPool",
        "ConnectionListener",
        "WebViewClient",
        "Dispatcher",
        "Scheduler",
        "ScissorStack",
        "BoxTree",
        "JsonReader",
        "JsonWriter",
        "Segment",
        "TraceMachine",
        "Compilation",
        "LambdaExp",
        "ApplyExp",
        "NodeConstructor",
        # Added: local operation classes
        "NetworkBridge",
        "HttpResponseImpl",
        "HttpMethod",
        "UriComponents",
        "ImageSource",
        "ImageLoader",
        "GlideUtils",
        "FileUtils",
        "ObjectMap",
        "TimSort",
        "OutputStack",
        "StackFilter",
        "LookupChain",
        "ContainerStack",
        "LuaState",
        "Translator",
        "EffectProcessor",
        "EffectMapper",
        "ValidationResultStack",
        "PendingPostQueue",
        "EventFlowGovernor",
        "ScenesManager",
        "BaseFragmentStateAdapter",
        "RVBaseAdapter",
        "DeepLinkNavigator",
        "DeepLink",
        "CookieUtil",
        "AuthenticatorAdapter",
        "ServerManagedPolicy",
        "SecretDataUtils",
        "PermissionUtils",
        "Connectivity",
        "ConnectivityUtils",
        "PreferenceUtil",
        "FileAppender",
        "MockLocalServer",
        # Added: more local op classes (compact)
        "HttpClientFactory",
        "HttpClientBuilder",
        "RequestQueue",
        "RequestBuilder",
        "ResponseParser",
        "ResponseHandler",
        "ResponseConverter",
        "BodyConverter",
        "PayloadParser",
        "PayloadHandler",
        "ConnectionManager",
        "ConnectionFactory",
        "ConnectionHandler",
        "SocketFactory",
        "SSLSocketFactory",
        "Interceptor",
        "PushQueue",
        "PushHandler",
        "PushManager",
        "PushParser",
        "NotificationHandler",
        "NotificationManager",
        "FeedbackHandler",
        "FeedbackManager",
        "PayloadBuilder",
        "URLBuilder",
        "URLParser",
        "URIBuilder",
        "URIParser",
        "HTTPBuilder",
        "HTTPParser",
        "SocketBuilder",
        "StreamBuilder",
        "BufferBuilder",
        "DataBuilder",
        "EventBuilder",
        "MessageBuilder",
        "TaskBuilder",
        "JobBuilder",
        "ConfigBuilder",
        "QueryBuilder",
        "FilterBuilder",
        "ServerBuilder",
        "ClientBuilder",
        "TrackerBuilder",
        "LoggerBuilder",
        "ReporterBuilder",
        "SenderBuilder",
        "ReceiverBuilder",
        "DispatcherBuilder",
        "SchedulerBuilder",
        "ExecutorBuilder",
        # Added: URL/URI handler classes
        "UrlHandler",
        "UrlHelper",
        "UrlStrategy",
        "UrlMatcher",
        "UriMatcher",
        "UrlParser",
        "UriParser",
        "UrlValidator",
        "UriValidator",
        "UrlRewriter",
        "UrlFilter",
        "UrlEncoder",
        "UrlDecoder",
        "MacroHelper",
        "MacroProcessor",
        # Added: browser-related
        "BrowserUtils",
        "BrowserActivity",
        "BrowserHelper",
        "BrowserLauncher",
        "ChromeCustomTabs",
        "WebViewHelper",
        "WebViewFragment",
        # Added: push management (no send)
        "PushClient",
        "PushProvider",
        "PushReceiver",
        "PushService",
        "PushUtils",
        "PushPreference",
        "PushDataManager",
        "PushLocalImpl",
        "PushRegistrator",
        "FcmListenerService",
        "FcmManager",
        # Added: Headers/Params classes
        "HttpHeaders",
        "RequestParams",
        "RequestInfo",
        "QueryParams",
        # Added: parser/tokenizer
        "TypeParser",
        "MyTokenizer",
        "TokenParser",
        # Added: data structures
        "ValidationPath",
        "DestructorList",
        "PrettyWriter",
        "Inlist",
        # Added: diagnostics/debug
        "DiagnosticsTracker",
        "DebugInfoAnalyticsTracker",
        "DiagnosticsHelper",
        # Added: connection state management
        "ConnectionUtils",
        "CellularConnectionUtils",
        "ConnectionReceiver",
        "ConnectionCallback",
        # Added: local storage/config
        "InAppStore",
        "InAppAssetsStore",
        "FileStore",
        "PreferenceStore",
        "LocalRepositoryImpl",
        "CoreRepository",
        # Added: Stetho debug
        "ServerManager",
        "NetworkEventReporter",
        # Added: payment/billing (local)
        "InAppBillingHelper",
        "BillingWrapper",
        "StoreManager",
        # Added: permission/security
        "PermissionCheckerFragment",
        "SafeBrowsingApi",
        "GeolocationHeader",
        # Added: image load
        "HttpBitmapLoader",
        "BitmapLoader",
        "ImageDownloader",
        "UniversalImageLoader",
        # Added: WebSocket internals
        "WebSocketImpl",
        "FramedConnection",
        # Added: SDK internals
        "InstrumentationCallbacks",
        "SDKMonitorUtils",
        "SavedState",
        # Added: event/callback handling
        "EventQueueManager",
        "EventFlowGovernor",
        "AppEventsLogger",
        "MarketingLogger",
        # Added: API helper classes
        "LegacyApiHelper",
        "ApiUrlsProvider",
        "ApiFactory",
        # Added: URL/URI handler classes (supplement)
        "UrlComparator", "UriComparator", "UrlNormalizer", "UriNormalizer",
        "UrlExtractor", "UriExtractor", "UrlResolver", "UriResolver",
        "UrlSanitizer", "UriSanitizer", "UrlScheme", "UriScheme",
        # Added: HTTP utility classes
        "HttpUtils", "HttpHelper", "HttpTool", "HttpUtil",
        "OkHttpUtils", "OkHttpHelper", "RetrofitHelper",
        "VolleyHelper", "VolleyUtils",
        # Added: connection utility classes
        "ConnectionHelper", "ConnectionTool", "ConnectivityHelper",
        "NetworkHelper", "NetworkTool", "NetworkUtils",
        # Added: request/response handler classes
        "RequestHelper", "RequestTool", "RequestUtils",
        "ResponseHelper", "ResponseTool", "ResponseUtils",
        # Added: push handler classes (supplement)
        "PushHelper", "PushTool", "PushNotificationHelper",
        "NotificationHelper", "NotificationTool", "NotificationUtils",
        "FcmHelper", "FcmUtils", "GcmHelper", "GcmUtils",
        # Added: Payload handler classes
        "PayloadHelper", "PayloadTool", "PayloadUtils",
        "PayloadProcessor", "PayloadConverter",
        # Added: Body handler classes
        "BodyHelper", "BodyTool", "BodyUtils",
        "BodyProcessor", "BodyConverter",
        # Added: Socket handler classes
        "SocketHelper", "SocketTool", "SocketUtils",
        "SocketProcessor", "SocketConverter",
        # Added: DNS handler classes
        "DnsHelper", "DnsTool", "DnsUtils",
        "DnsProcessor", "DnsResolver",
        # Added: Beacon handler classes
        "BeaconHelper", "BeaconTool", "BeaconUtils",
        "BeaconProcessor", "BeaconScanner",
        # Added: Feedback handler classes
        "FeedbackHelper", "FeedbackTool", "FeedbackUtils",
        "FeedbackProcessor", "FeedbackDialog",
        # Added: Server handler classes
        "ServerHelper", "ServerTool", "ServerUtils",
        "ServerConfig", "ServerInfo", "ServerState",
        # Added: Endpoint handler classes
        "EndpointHelper", "EndpointTool", "EndpointUtils",
        "EndpointConfig", "EndpointProvider",
        # Added: Token handler classes
        "TokenHelper", "TokenTool", "TokenUtils",
        "TokenProcessor", "TokenProvider",
        # Added: Session handler classes
        "SessionHelper", "SessionTool", "SessionUtils",
        "SessionProcessor", "SessionProvider",
        # Added: Cookie handler classes
        "CookieHelper", "CookieTool", "CookieUtils",
        "CookieProcessor", "CookieProvider",
        # Added: Header handler classes
        "HeaderHelper", "HeaderTool", "HeaderUtils",
        "HeaderProcessor", "HeaderProvider",
        # Added: Param handler classes
        "ParamHelper", "ParamTool", "ParamUtils",
        "ParamProcessor", "ParamProvider",
        # Added: Query handler classes
        "QueryHelper", "QueryTool", "QueryUtils",
        "QueryProcessor", "QueryProvider",
        # Added: SSL/TLS handler classes
        "SslHelper", "SslTool", "SslUtils",
        "TlsHelper", "TlsTool", "TlsUtils",
        # Added: WebView handler classes (supplement)
        "WebViewUtils", "WebViewTool", "WebViewProcessor",
        "WebViewCallback", "WebViewListener",
        # Added: Browser handler classes (supplement)
        "BrowserCallback", "BrowserListener", "BrowserProcessor",
        # Added: Download handler classes
        "DownloadHelper", "DownloadTool", "DownloadUtils",
        "DownloadProcessor", "DownloadManager",
        # Added: Upload handler classes
        "UploadHelper", "UploadTool", "UploadUtils",
        "UploadProcessor",
        # Added: Stream handler classes
        "StreamHelper", "StreamTool", "StreamUtils",
        "StreamProcessor", "StreamReader", "StreamWriter",
        # Added: Buffer handler classes
        "BufferHelper", "BufferTool", "BufferUtils",
        "BufferProcessor", "BufferReader", "BufferWriter",
        # Added: Data handler classes
        "DataHelper", "DataTool", "DataUtils",
        "DataProcessor", "DataProvider",
        # Added: Event handler classes
        "EventHelper", "EventTool", "EventUtils",
        "EventProcessor", "EventProvider",
        # Added: Message handler classes
        "MessageHelper", "MessageTool", "MessageUtils",
        "MessageProcessor", "MessageProvider",
        # Added: Task handler classes
        "TaskHelper", "TaskTool", "TaskUtils",
        "TaskProcessor", "TaskProvider",
        # Added: Job handler classes
        "JobHelper", "JobTool", "JobUtils",
        "JobProcessor", "JobProvider",
        # Added: Config handler classes
        "ConfigHelper", "ConfigTool", "ConfigUtils",
        "ConfigProcessor", "ConfigProvider",
        # Added: Cache handler classes (supplement)
        "CacheHelper", "CacheTool", "CacheUtils",
        "CacheProcessor", "CacheProvider",
        # Added: Storage handler classes
        "StorageHelper", "StorageTool", "StorageUtils",
        "StorageProcessor", "StorageProvider",
        # Added: Preference handler classes
        "PreferenceHelper", "PreferenceTool", "PreferenceUtils",
        "PreferenceProcessor", "PreferenceProvider",
        # Added: File handler classes
        "FileHelper", "FileTool",
        "FileProcessor", "FileProvider",
        # Added: Path handler classes
        "PathHelper", "PathTool", "PathUtils",
        "PathProcessor", "PathProvider",
        # Added: Uri handler classes (supplement)
        "UriHelper", "UriTool", "UriUtils",
        "UriProcessor", "UriProvider",
        # Added: Url handler classes (supplement)
        "UrlTool", "UrlUtils",
        "UrlProcessor", "UrlProvider",
        # Added: Link handler classes
        "LinkHelper", "LinkTool", "LinkUtils",
        "LinkProcessor", "LinkProvider",
        # Added: DeepLink handler classes
        "DeepLinkHelper", "DeepLinkTool", "DeepLinkUtils",
        "DeepLinkProcessor", "DeepLinkProvider",
        # Added: Scheme handler classes
        "SchemeHelper", "SchemeTool", "SchemeUtils",
        "SchemeProcessor", "SchemeProvider",
        # Added: Intent handler classes
        "IntentHelper", "IntentTool", "IntentUtils",
        "IntentProcessor", "IntentProvider",
        # Added: Activity handler classes
        "ActivityHelper", "ActivityTool", "ActivityUtils",
        "ActivityProcessor", "ActivityProvider",
        # Added: Fragment handler classes
        "FragmentHelper", "FragmentTool", "FragmentUtils",
        "FragmentProcessor", "FragmentProvider",
        # Added: View handler classes
        "ViewHelper", "ViewTool", "ViewUtils",
        "ViewProcessor", "ViewProvider",
        # Added: Dialog handler classes
        "DialogHelper", "DialogTool", "DialogUtils",
        "DialogProcessor", "DialogProvider",
        # Added: Toast handler classes
        "ToastHelper", "ToastTool", "ToastUtils",
        "ToastProcessor", "ToastProvider",
        # Added: Snackbar handler classes
        "SnackbarHelper", "SnackbarTool", "SnackbarUtils",
        "SnackbarProcessor", "SnackbarProvider",
        # Added: Notification handler classes (supplement)
        "NotificationProcessor", "NotificationProvider",
        # Added: Permission handler classes
        "PermissionHelper", "PermissionTool", "PermissionUtils",
        "PermissionProcessor", "PermissionProvider",
        # Added: Security handler classes
        "SecurityHelper", "SecurityTool", "SecurityUtils",
        "SecurityProcessor", "SecurityProvider",
        # Added: Crypto handler classes
        "CryptoHelper", "CryptoTool", "CryptoUtils",
        "CryptoProcessor", "CryptoProvider",
        # Added: Encryption handler classes
        "EncryptionHelper", "EncryptionTool", "EncryptionUtils",
        "EncryptionProcessor", "EncryptionProvider",
        # Added: Decryption handler classes
        "DecryptionHelper", "DecryptionTool", "DecryptionUtils",
        "DecryptionProcessor", "DecryptionProvider",
        # Added: Hash handler classes
        "HashHelper", "HashTool", "HashUtils",
        "HashProcessor", "HashProvider",
        # Added: Signature handler classes
        "SignatureHelper", "SignatureTool", "SignatureUtils",
        "SignatureProcessor", "SignatureProvider",
        # Added: Verification handler classes
        "VerificationHelper", "VerificationTool", "VerificationUtils",
        "VerificationProcessor", "VerificationProvider",
        # Added: Validation handler classes
        "ValidationHelper", "ValidationTool", "ValidationUtils",
        "ValidationProcessor", "ValidationProvider",
        # Added: Parsing handler classes
        "ParsingHelper", "ParsingTool", "ParsingUtils",
        "ParsingProcessor", "ParsingProvider",
        # Added: Formatting handler classes
        "FormattingHelper", "FormattingTool", "FormattingUtils",
        "FormattingProcessor", "FormattingProvider",
        # Added: Encoding handler classes
        "EncodingHelper", "EncodingTool", "EncodingUtils",
        "EncodingProcessor", "EncodingProvider",
        # Added: Decoding handler classes
        "DecodingHelper", "DecodingTool", "DecodingUtils",
        "DecodingProcessor", "DecodingProvider",
        # Added: Serialization handler classes
        "SerializationHelper", "SerializationTool", "SerializationUtils",
        "SerializationProcessor", "SerializationProvider",
        # Added: Deserialization handler classes
        "DeserializationHelper", "DeserializationTool", "DeserializationUtils",
        "DeserializationProcessor", "DeserializationProvider",
        # Added: Conversion handler classes
        "ConversionHelper", "ConversionTool", "ConversionUtils",
        "ConversionProcessor", "ConversionProvider",
        # Added: Transformation handler classes
        "TransformationHelper", "TransformationTool", "TransformationUtils",
        "TransformationProcessor", "TransformationProvider",
        # Added: Mapping handler classes
        "MappingHelper", "MappingTool", "MappingUtils",
        "MappingProcessor", "MappingProvider",
        # Added: Binding handler classes
        "BindingHelper", "BindingTool", "BindingUtils",
        "BindingProcessor", "BindingProvider",
        # Added: Injection handler classes
        "InjectionHelper", "InjectionTool", "InjectionUtils",
        "InjectionProcessor", "InjectionProvider",
        # Added: Factory handler classes (supplement)
        "FactoryHelper", "FactoryTool", "FactoryUtils",
        "FactoryProcessor", "FactoryProvider",
        # Added: Builder handler classes (supplement)
        "BuilderHelper", "BuilderTool", "BuilderUtils",
        "BuilderProcessor", "BuilderProvider",
        # Added: Adapter handler classes
        "AdapterHelper", "AdapterTool", "AdapterUtils",
        "AdapterProcessor", "AdapterProvider",
        # Added: Wrapper handler classes
        "WrapperHelper", "WrapperTool", "WrapperUtils",
        "WrapperProcessor", "WrapperProvider",
        # Added: Proxy handler classes
        "ProxyHelper", "ProxyTool", "ProxyUtils",
        "ProxyProcessor", "ProxyProvider",
        # Added: Delegate handler classes
        "DelegateHelper", "DelegateTool", "DelegateUtils",
        "DelegateProcessor", "DelegateProvider",
        # Added: Callback handler classes
        "CallbackHelper", "CallbackTool", "CallbackUtils",
        "CallbackProcessor", "CallbackProvider",
        # Added: Listener handler classes
        "ListenerHelper", "ListenerTool", "ListenerUtils",
        "ListenerProcessor", "ListenerProvider",
        # Added: Observer handler classes
        "ObserverHelper", "ObserverTool", "ObserverUtils",
        "ObserverProcessor", "ObserverProvider",
        # Added: Handler handler classes (supplement)
        "HandlerHelper", "HandlerTool", "HandlerUtils",
        "HandlerProcessor", "HandlerProvider",
        # Added: Executor handler classes
        "ExecutorHelper", "ExecutorTool", "ExecutorUtils",
        "ExecutorProcessor", "ExecutorProvider",
        # Added: Scheduler handler classes (supplement)
        "SchedulerHelper", "SchedulerTool", "SchedulerUtils",
        "SchedulerProcessor", "SchedulerProvider",
        # Added: Dispatcher handler classes (supplement)
        "DispatcherHelper", "DispatcherTool", "DispatcherUtils",
        "DispatcherProcessor", "DispatcherProvider",
        # Added: Queue handler classes
        "QueueHelper", "QueueTool", "QueueUtils",
        "QueueProcessor", "QueueProvider",
        # Added: Pool handler classes
        "PoolHelper", "PoolTool", "PoolUtils",
        "PoolProcessor", "PoolProvider",
        # Added: Manager handler classes (supplement)
        "ManagerHelper", "ManagerTool", "ManagerUtils",
        "ManagerProcessor", "ManagerProvider",
        # Added: Service handler classes
        "ServiceHelper", "ServiceTool", "ServiceUtils",
        "ServiceProcessor", "ServiceProvider",
        # Added: Repository handler classes
        "RepositoryHelper", "RepositoryTool", "RepositoryUtils",
        "RepositoryProcessor", "RepositoryProvider",
        # Added: Dao handler classes
        "DaoHelper", "DaoTool", "DaoUtils",
        "DaoProcessor", "DaoProvider",
        # Added: Database handler classes
        "DatabaseHelper", "DatabaseTool", "DatabaseUtils",
        "DatabaseProcessor", "DatabaseProvider",
        # Added: Sql handler classes
        "SqlHelper", "SqlTool", "SqlUtils",
        "SqlProcessor", "SqlProvider",
        # Added: Cursor handler classes
        "CursorHelper", "CursorTool", "CursorUtils",
        "CursorProcessor", "CursorProvider",
        # Added: ContentProvider handler classes
        "ContentProviderHelper", "ContentProviderTool", "ContentProviderUtils",
        "ContentProviderProcessor",
        # Added: ContentResolver handler classes
        "ContentResolverHelper", "ContentResolverTool", "ContentResolverUtils",
        "ContentResolverProcessor",
        # Added: Broadcast handler classes
        "BroadcastHelper", "BroadcastTool", "BroadcastUtils",
        "BroadcastProcessor", "BroadcastProvider",
        # Added: Receiver handler classes
        "ReceiverHelper", "ReceiverTool", "ReceiverUtils",
        "ReceiverProcessor", "ReceiverProvider",
        # Added: Sender handler classes
        "SenderHelper", "SenderTool", "SenderUtils",
        "SenderProcessor", "SenderProvider",
        # Added: Tracker handler classes
        "TrackerHelper", "TrackerTool", "TrackerUtils",
        "TrackerProcessor", "TrackerProvider",
        # Added: Logger handler classes
        "LoggerHelper", "LoggerTool", "LoggerUtils",
        "LoggerProcessor", "LoggerProvider",
        # Added: Reporter handler classes
        "ReporterHelper", "ReporterTool", "ReporterUtils",
        "ReporterProcessor", "ReporterProvider",
        # Added: Analytics handler classes
        "AnalyticsHelper", "AnalyticsTool", "AnalyticsUtils",
        "AnalyticsProcessor", "AnalyticsProvider",
        # Added: Metrics handler classes
        "MetricsHelper", "MetricsTool", "MetricsUtils",
        "MetricsProcessor", "MetricsProvider",
        # Added: Monitor handler classes
        "MonitorHelper", "MonitorTool", "MonitorUtils",
        "MonitorProcessor", "MonitorProvider",
        # Added: Profiler handler classes
        "ProfilerHelper", "ProfilerTool", "ProfilerUtils",
        "ProfilerProcessor", "ProfilerProvider",
        # Added: Debugger handler classes
        "DebuggerHelper", "DebuggerTool", "DebuggerUtils",
        "DebuggerProcessor", "DebuggerProvider",
        # Added: Tester handler classes
        "TesterHelper", "TesterTool", "TesterUtils",
        "TesterProcessor", "TesterProvider",
        # Added: Mock handler classes
        "MockHelper", "MockTool", "MockUtils",
        "MockProcessor", "MockProvider",
        # Added: Stub handler classes
        "StubHelper", "StubTool", "StubUtils",
        "StubProcessor", "StubProvider",
        # Added: Fake handler classes
        "FakeHelper", "FakeTool", "FakeUtils",
        "FakeProcessor", "FakeProvider",
        # Added: Dummy handler classes
        "DummyHelper", "DummyTool", "DummyUtils",
        "DummyProcessor", "DummyProvider",
        # Added: Jetty server-side classes(not client send)
        "HttpConnection$RequestHandler", "HttpGenerator", "HttpFields",
        "SocketConnector", "mortbay.jetty",
        # Added: local queue classes
        "TaskQueue", "EventsQueue", "SecureQueue", "FilteringEventQueue",
        "DefaultChannel", "PendingPostQueue",
        # Added: lifecycle/navigation classes
        "LifecycleStateWatcher", "CITActivity",
        # Added: XML/data structure classes
        "Stack",
        # Added: callbacks/listeners classes
        "HttpClientCallbackCore", "CallbackCore",
        # Added: download manager classes
        "SobotDownload", "SobotDownloadTask", "FileLoader",
        "DownloadMgrInitialParams",
        # Added: URL handling classes(supplement)
        "UrlBarData", "BookmarkManagerCoordinator", "TabModelOrchestrator",
        "BlueshiftLinksHandler", "ArticleUrlIdentifier",
        # Added: config/endpoint classes
        "Endpoints", "DomainMapping", "RegionMetadataParser",
        # Added: error handling classes
        "RouteException", "GmsClientEventManager", "ErrorHandler",
        # Added: request builder classes(no network send)
        "_RequestCommonKt", "DefaultRequest",
        # Added: other local handler classes
        "CharEscapers", "Path", "NodeTree", "PointOfSale",
        "AdobeCloud", "DnsServiceKt", "FetchUrl", "FetchUrlImpHurlStack",
        # Added: Handler/Delivery classes
        "HandlerDelivery", "PlayHavenRequest",
        # Added: Logger classes (local log)
        "LogUtils", "Logger",
        # Added: Tracker classes (local trace)
        "ExtraDataBeaconTracker",
        # Added: default interface impl classes
        "DefaultImpls", "StaticMethodsWrapper",
        # Added: URL/URI handler classes
        "UriUtil", "MobiSageURIUtility", "UrlBarCoordinator",
        "UrlRewriter", "UrlFormatter", "UrlNormalizer", "UrlSanitizer",
        "UriFormatter", "UriNormalizer", "UriSanitizer",
        # Added: Chromium/browser internal classes
        "OmniboxResourceProvider", "ChromeActivity", "ChromeBrowser",
        "OmniboxSuggestion", "OmniboxAction", "OmniboxResult",
        # Added: network/connection state classes
        "NetworkChangeNotifier", "ConnectionTracker", "ConnectivityTracker",
        "NetworkStateTracker", "ConnectionStateTracker",
        # Added: config/request builder classes
        "HttpURLConnectionWebRequest", "ChannelServiceHttpClient",
        "HttpRequestConfig", "HttpClientConfig", "RequestConfig",
        # Added: Payload/Body handler classes
        "CrashlyticsReport", "OSNotification", "PayloadStore",
        "PayloadCache", "PayloadStorage", "BodyStore", "BodyCache",
        # Added: push handler classes
        "PushAutoTrackHelper", "PushNotifications", "JioFirebaseMessagingService",
        "JPushHelper", "JPushManager", "JPushService",
        "PushTokenManager", "PushTokenStore", "PushTokenCache",
        # Added: WebView/browser Activity/View classes
        "RedesignHomeActivity", "ZAdsActivity", "ServerSideAdWebViewActivity",
        "WebViewActivity", "BrowserActivity", "ChromeTabActivity",
        # Added: local queue classes
        "FileDownloadMessageStation", "DownloadMessageQueue", "DownloadTaskQueue",
        # Added: other local handler classes
        "ExceptionWrapperExtensionKt", "ConfigLogic", "NetworkRequestData",
        "Http1xStream", "AmazonHttpClient", "RetrofitClient",
        "LocalSocketServer", "HttpDnsManager", "PayTask",
        # Added: Stetho debug classes
        "StethoServer", "StethoInspector", "StethoInitializer",
        # Added: Flutter navigation classes
        "FlutterNavigator", "ByjusFlutterNavigator",
        # Added: CIT navigation classes
        "CITPreviewITActivity", "ScreenNavigation",
    )


    """
    Whether the API signature is a candidate for sending data to an external server.
    """
    sig_before_params = API_signature.split("(")[0]
    parts = sig_before_params.rsplit(".", 1)
    class_part = parts[0] if len(parts) > 1 else ""
    
    # Exclude Dagger-generated classes (name suffixes)
    skip_dagger = False
    for suffix in _DAGGER_CLASS_SUFFIXES:
        if suffix in sig_before_params:
            skip_dagger = True
            return False
    
    # Exclude class names ending with Factory/Builder/Module
    skip_factory = False
    for ending in _CLASS_NAME_EXCLUDE_ENDINGS:
        if class_part.endswith(ending):
            skip_factory = True
            return False
    
    # Exclude local data source classes
    skip_local = False
    for kw in _LOCAL_CLASS_KEYWORDS:
        if kw in class_part:
            skip_local = True
            return False
    
    # Exclude local op classes (e.g. URLContainer, ConnectionPool, WebViewClient)
    skip_local_op = False
    for kw in _LOCAL_OPERATION_CLASS_KEYWORDS:
        if kw in class_part:
            skip_local_op = True
            return False
    
    # Exclude store/get methods on Storage classes
    method_name = get_method_name_from_signature(API_signature)
    if "Storage" in class_part:
        method_lower = method_name.lower()
        if method_lower.startswith("store") or method_lower.startswith("get") or method_lower.startswith("save") or method_lower.startswith("load"):
            return False
    
    method_name = get_method_name_from_signature(API_signature)
    # Skip if method_name is a single character
    if len(method_name) == 1:
        return False
    method_lower = method_name.lower()
    # If method has noisy tokens post/put/delete/request/connect/send,
    # keep only if full signature has clear network keywords
    lower_tokens = [t.lower() for t in _tokens_from_method_name(method_name)]
    if any(t in {"post", "put", "delete", "request", "connect", "send"} for t in lower_tokens):
        lower_sig = API_signature.lower()
        if not any(k in lower_sig for k in _HTTP_NAME_KEYWORDS):
            return False
    
    # Extra constraints on push
    # Exclude protobuf pushLimit, local queue push, RN push, etc.
    if "push" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude obvious local push ops
        if "protobuf" in lower_sig or "limit" in lower_tokens:
            return False
        if "queue" in lower_sig and "event" not in lower_sig:
            return False
        if "nativearray" in lower_sig or "jsonwriter" in lower_sig:
            return False
        # Exclude compiler/data-structure internal push
        if "gnu." in lower_sig or "okio" in lower_sig or "segment" in lower_sig:
            return False
        # Exclude local push handling (display, parse, configure)
        if any(kw in method_lower for kw in ["execute", "handle", "show", "parse", "save", "remove", "disable", "init", "add", "get", "record", "notify"]):
            if "token" not in method_lower and "server" not in method_lower:
                return False
    
    # Payload keyword: exclude local payload handling
    if "payload" in lower_tokens:
        # Exclude local payload parse/encrypt/write/get
        if any(t in lower_tokens for t in ["encrypt", "decrypt", "parse", "write", "add", "get", "from", "to", "filter", "handle", "record"]):
            return False
    
    # URL/URI keywords: exclude pure parse/get/encode
    # These only manipulate URL strings, no send
    method_lower = method_name.lower()
    if "url" in lower_tokens or "uri" in lower_tokens:
        # Exclude getXxxUrl/getXxxUri (return URL string)
        if method_lower.startswith("get") and (method_lower.endswith("url") or method_lower.endswith("uri")):
            return False
        # Exclude parseXxxUrl/parseXxxUri
        if "parse" in lower_tokens:
            return False
        # Exclude xxxUrlEncode/xxxUrlDecode
        if "encode" in lower_tokens or "decode" in lower_tokens:
            return False
        # Exclude fixUrl/formatUrl/makeUrl URL helpers
        if any(t in lower_tokens for t in ["fix", "format", "make", "resolve", "normalize"]):
            return False
        # Exclude getXxx returning String/Uri
        if method_lower.startswith("get") and ("string" in API_signature.lower().split(")")[-1] or "uri" in API_signature.lower().split(")")[-1]):
            return False
    
    # connection keyword: exclude state/result methods
    if "connection" in lower_tokens:
        # Exclude connection state methods
        if any(t in lower_tokens for t in ["type", "result", "status", "state", "closed", "opened", "idle", "failed", "error"]):
            return False
        # Exclude getConnection/openConnection (object creation, no direct send)
        if method_lower.startswith("get") or method_lower.startswith("open") or method_lower.startswith("find"):
            return False
    
    # submit/enqueue: exclude local pool/queue
    if "submit" in lower_tokens or "enqueue" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude local task submit (Runnable, Callable, Task)
        if "runnable" in lower_sig or "callable" in lower_sig:
            return False
        # Exclude local event bus
        if "subscription" in lower_sig or "eventbus" in lower_sig or "poster" in lower_sig:
            return False
        # Exclude Dispatcher/Scheduler enqueue
        if "dispatcher" in lower_sig or "scheduler" in lower_sig:
            return False
        # Exclude diagnostics/identity/perf internal queues
        if "diagnostics" in lower_sig or "identity" in lower_sig or "firebaseperf" in lower_sig:
            return False
        # Exclude Picasso dispatchSubmit
        if "picasso" in lower_sig:
            return False
        # Exclude RegistrationIntentService enqueue
        if "registrationintentservice" in lower_sig:
            return False
        # Exclude RecyclerView list submit
        if "list" in lower_sig and ("adapter" in lower_sig or "recyclerview" in lower_sig):
            return False
        # Exclude PendingPostQueue
        if "pendingpost" in lower_sig:
            return False
        # Exclude Google Play Games score submit
        if "score" in lower_tokens and "games" in lower_sig:
            return False
        # Exclude Drawee report submit
        if "drawee" in lower_sig or "datasource" in lower_sig:
            return False
        # Exclude local task handlers
        if "taskhandler" in lower_sig or "asynchandler" in lower_sig:
            return False
    
    # report keyword: exclude local log/error report
    if "report" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude CloseGuard etc. local report
        if "closeguard" in lower_sig or "defaultreporter" in lower_sig:
            return False
        # Exclude char detection report
        if "chardet" in lower_sig or "nsdetector" in lower_sig:
            return False
        # Exclude exception/error report (local)
        if "throwable" in lower_sig or "exception" in lower_sig:
            return False
        # Exclude StringBuilder report (local log)
        if "stringbuilder" in lower_sig:
            return False
        # Exclude local click/url report
        if "click" in method_lower and "url" in method_lower:
            return False
    
    # track keyword: exclude local request tracing (Glide, Picasso)
    if "track" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude image-load lib local trace
        if "glide" in lower_sig or "picasso" in lower_sig or "fresco" in lower_sig:
            return False
        # Exclude RequestManager.track (local req mgmt)
        if "requestmanager" in lower_sig:
            return False
        # Exclude empty impl classes
        if "emptyimplementation" in lower_sig or "nullwrapper" in lower_sig:
            return False
        # Exclude local native tracker (e.g. face)
        if "nativerttracker" in lower_sig or "ufotosoft" in lower_sig:
            return False
    
    # http keyword: exclude headers/errors/client getters
    if "http" in lower_tokens:
        # Exclude HTTP header handling
        if any(t in lower_tokens for t in ["header", "headers"]):
            return False
        # Exclude HTTP client get/create
        if method_lower.startswith("get") and "client" in lower_tokens:
            return False
        # Exclude HTTP error handling
        if any(t in lower_tokens for t in ["error", "failure", "exception"]):
            return False
        # Exclude HTTP version parse
        if "version" in lower_tokens or "parse" in lower_tokens:
            return False
        # Exclude HTTP response handling (no send)
        if method_lower.startswith("retrieve") or method_lower.startswith("read"):
            return False
    
    # body keyword: exclude local body handling
    if "body" in lower_tokens:
        # Exclude local body encode/write/add
        if any(t in lower_tokens for t in ["encoded", "encode", "write", "add", "to"]):
            return False
        # Exclude getXxxBody
        if method_lower.startswith("get"):
            return False
    
    # request keyword: extra exclusions (HTTP gate exists)
    if "request" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude request interceptor/listener add
        if "interceptor" in lower_sig or "listener" in lower_sig:
            return False
        # Exclude request header handling
        if "header" in lower_tokens or "property" in lower_tokens:
            return False
        # Exclude request date/time get
        if "date" in lower_tokens or "time" in lower_tokens:
            return False
        # Exclude beforeExecuteRequest etc.
        if method_lower.startswith("before"):
            return False
        # Exclude request body convert/wrap
        if "converter" in lower_sig or "wrapper" in lower_sig:
            return False
        # Exclude addRequest (local queue)
        if method_lower == "addrequest":
            return False
    
    # server keyword: exclude local server config/state
    if "server" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude server config getters/reset
        if any(t in lower_tokens for t in ["config", "configuration", "time", "timestamp", "error", "delay"]):
            return False
        # Exclude server response handling
        if any(t in lower_tokens for t in ["response", "json", "values"]):
            return False
        # Exclude local server (e.g. NanoHTTPD)
        if "nano" in lower_sig or "local" in lower_sig or "mock" in lower_sig:
            return False
        # Exclude getXxxServer
        if method_lower.startswith("get") or method_lower.startswith("save") or method_lower.startswith("reset"):
            return False
        # Exclude acceptHandshakeAsServer
        if "handshake" in lower_tokens or "accept" in lower_tokens:
            return False
        # Exclude forServerTaggedQuery
        if "tagged" in lower_tokens or "query" in lower_tokens:
            return False
    
    # send keyword: extra exclusions
    if "send" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude sendSuccessResultCallback (local cb)
        if "callback" in lower_sig and "success" in lower_sig:
            return False
        # Exclude sendRetryMessage (local msg)
        if "retry" in lower_tokens or "failure" in lower_tokens:
            return False
        # Exclude NanoHTTPD sendAlbumData/sendResponse
        if "nano" in lower_sig or "album" in lower_sig:
            return False
    
    # put keyword: exclude Headers/Params.put
    if "put" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude Headers put/putAll
        if "headers" in lower_sig or "httpheaders" in lower_sig:
            return False
        # Exclude Params put
        if "params" in lower_sig or "requestinfo" in lower_sig:
            return False
        # Exclude putLongField etc.
        if "field" in lower_tokens or "long" in lower_tokens:
            return False
        # Exclude putPath/putStatuscodes
        if "path" in lower_tokens or "status" in lower_tokens:
            return False
    
    # enqueue keyword: exclude non-network enqueue
    if "enqueue" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude GMS enqueue (local task)
        if "gms.common.api" in lower_sig:
            return False
        # Exclude DestructorList/PrettyWriter structures
        if "destructor" in lower_sig or "prettywriter" in lower_sig:
            return False
        # Exclude Envelope.enqueue
        if "envelope" in lower_sig:
            return False
        # Exclude avatye/pointhome internal queues
        if "avatye" in lower_sig or "pointhome" in lower_sig:
            return False
    
    # feedback keyword: exclude local feedback UI
    if "feedback" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude show feedback dialog
        if "show" in lower_tokens or "dialog" in lower_sig:
            return False
        # Exclude feedback queue add (local)
        if "queue" in lower_sig or "add" in lower_tokens:
            return False
        # Exclude feedback listeners
        if "listener" in lower_sig:
            return False
        # Exclude local feedback data handling
        if "parse" in lower_tokens or "values" in lower_tokens:
            return False
    
    # endpoint keyword: exclude endpoint config get
    if "endpoint" in lower_tokens:
        # Exclude getXxxEndpoint
        if method_lower.startswith("get"):
            return False
        # Exclude fromEndpoint factory
        if method_lower.startswith("from"):
            return False
    
    # socket keyword: exclude local socket ops
    if "socket" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude socket factory get
        if "factory" in lower_sig:
            return False
        # Exclude socket address get
        if "address" in lower_tokens or method_lower.startswith("get"):
            return False
        # Exclude socket client register
        if "register" in lower_tokens or "delegate" in lower_tokens:
            return False
        # Exclude socket timeout
        if "timeout" in lower_tokens:
            return False
    
    # dns keyword: exclude DNS resolve/prefetch
    if "dns" in lower_tokens:
        # Exclude DNS data get
        if method_lower.startswith("get") or "data" in lower_tokens:
            return False
        # Exclude DNS prefetch
        if "prefetch" in lower_tokens or "mapping" in lower_tokens:
            return False
        # Exclude local DNS config
        if "local" in lower_tokens or "custom" in lower_tokens:
            return False
    
    # beacon keyword: exclude local beacon handling
    if "beacon" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude beacon scan handling
        if "scan" in lower_tokens or "process" in lower_tokens:
            return False
        # Exclude beacon key get
        if method_lower.startswith("get") or "key" in lower_tokens:
            return False
        # Exclude beacon tracker (local)
        if "tracker" in lower_sig and "extra" in lower_sig:
            return False
    
    # Exclude AspectJ _aroundBody
    if "_aroundbody" in method_lower:
        return False
    
    # Exclude access$ methods (Kotlin accessors)
    if method_lower.startswith("access$"):
        return False
    
    # Exclude Dagger injection methods
    if "$$nest$" in method_lower or "provides" in lower_tokens:
        return False
    
    # Added: exclude Jetty server-side (server code, not client send)
    if "mortbay.jetty" in API_signature.lower():
        return False
    
    # Added: stricter track constraints
    if "track" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude Logger.track (logging)
        if "logger" in lower_sig and "tracker" not in lower_sig:
            return False
        # Exclude beacon tracker (local)
        if "beacon" in lower_sig and "extradata" in lower_sig:
            return False
        # Exclude default interface impl
        if "defaultimpls" in lower_sig or "staticmethodswrapper" in lower_sig:
            return False
    
    # Added: stricter enqueue (supplement)
    if "enqueue" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude TaskQueue/EventsQueue/SecureQueue
        if "taskqueue" in lower_sig or "eventsqueue" in lower_sig or "securequeue" in lower_sig:
            return False
        # Exclude FilteringEventQueue
        if "filteringeventqueue" in lower_sig:
            return False
        # Exclude bolts.Task.enqueue
        if "bolts" in lower_sig:
            return False
        # Exclude revenuecat EventsManager.enqueue
        if "revenuecat" in lower_sig and "eventsmanager" in lower_sig:
            return False
        # Exclude superwall EventsQueue.enqueue
        if "superwall" in lower_sig and "eventsqueue" in lower_sig:
            return False
        # Exclude appcenter DefaultChannel.enqueue
        if "appcenter" in lower_sig and "defaultchannel" in lower_sig:
            return False
        # Exclude FileDownloadMessageStation.enqueue
        if "filedownloadmessagestation" in lower_sig:
            return False
        # Exclude qonversion/exponea ExtensionsKt.enqueue
        if "extensionskt" in lower_sig:
            return False
    
    # Added: exclude Handler.post (local Handler)
    if method_lower == "post":
        lower_sig = API_signature.lower()
        if "handlerdelivery" in lower_sig or "handler" in lower_sig:
            # Check Handler.post
            if "http" not in lower_sig:
                return False
    
    # Added: exclude connection methods (jsoup etc.)
    if method_lower == "connection":
        lower_sig = API_signature.lower()
        if "jsoup" in lower_sig or "document" in lower_sig:
            return False
    
    # Added: exclude connect (creation, not send)
    if method_lower == "connect":
        lower_sig = API_signature.lower()
        if "jsoup" in lower_sig or "httpconnection" in lower_sig:
            return False
        # Exclude Callback.connect
        if "callback" in lower_sig:
            return False
        # Exclude Okhttp/Https Connection.connect
        if "okhttpconnection" in lower_sig or "httpsconnection" in lower_sig:
            return False
        # Exclude HttpRequestUtil.connect
        if "httprequestutil" in lower_sig:
            return False
    
    # Added: exclude body setters (not send)
    if method_lower == "body":
        lower_sig = API_signature.lower()
        # Exclude DefaultRequest.body
        if "defaultrequest" in lower_sig or "bodyrequest" in lower_sig:
            return False
        # Exclude UploadRequest.body
        if "uploadrequest" in lower_sig:
            return False
        # Exclude HttpConnection$Request.requestBody
        if "httpconnection" in lower_sig and "request" in lower_sig:
            return False
    
    # Stricter body constraints (supplement)
    if "body" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude UploadRequest.body
        if "uploadrequest" in lower_sig:
            return False
        # Exclude HttpConnection$Request.requestBody
        if "httpconnection" in lower_sig and "request" in lower_sig:
            return False
    
    # Added: exclude put (HttpFields.put etc.)
    if method_lower == "put":
        lower_sig = API_signature.lower()
        # Exclude Jetty HttpFields.put
        if "httpfields" in lower_sig or "mortbay" in lower_sig:
            return False
        # Exclude MobonHttpService.put (build req)
        if "mobonhttpservice" in lower_sig:
            return False
    
    # Added: exclude push (data-structure push)
    if method_lower == "push":
        lower_sig = API_signature.lower()
        # Exclude Stack.push
        if "stack" in lower_sig and "xml" in lower_sig:
            return False
        # Exclude LifecycleStateWatcher.push
        if "lifecyclestatewatcher" in lower_sig:
            return False
        # Exclude tui.push (data structure)
        if lower_sig.startswith("tui."):
            return False
        # Exclude edg.push (ResourceRequest)
        if lower_sig.startswith("edg."):
            return False
        # Exclude CITPreviewITActivity.push (nav)
        if "citpreviewitactivity" in lower_sig or "screennavigation" in lower_sig:
            return False
        # Exclude ByjusFlutterNavigator.pushNamedAndRemoveUntil
        if "flutternavigator" in lower_sig:
            return False
    
    # Added: exclude access$ specific patterns in accessor methods
    if "access$" in method_lower:
        lower_sig = API_signature.lower()
        # Exclude access$transferLogsToServer etc. (accessors)
        if "transfer" in lower_sig or "generate" in lower_sig:
            return False
    
    # Added: exclude Chromium internals
    if "chromium.chrome.browser.omnibox" in API_signature.lower():
        return False
    
    # Added: exclude DNS-related local ops
    if "dns" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude HttpDnsManager call methods
        if "httpdnsmanager" in lower_sig:
            return False
        # Exclude addAllDNS (DNS config)
        if "addall" in lower_tokens:
            return False
    
    # Added: exclude Stetho local server
    if "stetho" in API_signature.lower() and "server" in API_signature.lower():
        return False
    
    # Added: exclude URL/URI string methods (local)
    if "url" in lower_tokens or "uri" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude extractUrl, patchUrl, urlString
        if any(kw in method_lower for kw in ["extract", "patch", "string", "split", "append", "compute", "ensure", "product", "convert", "replace", "add", "update", "base", "override", "redirect", "file", "maybe"]):
            return False
        # Exclude JWT/UserAgent handling
        if "jwt" in lower_sig or "useragent" in lower_sig:
            return False
        # Exclude CDN/Config/Image/Media
        if any(kw in lower_sig for kw in ["cdn", "config", "image", "media", "endpoint"]):
            return False
    
    # Added: exclude local push handling methods (not network send)
    if "push" in lower_tokens:
        lower_sig = API_signature.lower()
        # Exclude init/sync/register/launch/.../callback
        if any(kw in method_lower for kw in ["init", "sync", "register", "launch", "navigate", "dismiss", "parse", "wait", "notify", "realm", "downloader", "preview", "update", "pass", "callback", "does", "fetch", "toauth"]):
            return False
        # Exclude inAppPreviewPushUuid
        if "inapppreview" in lower_sig:
            return False
    
    # Added: exclude config/setup methods (local)
    if any(kw in lower_tokens for kw in ["config", "cache", "execute", "consume", "change", "apply", "read", "release", "record", "initialize", "obtain", "valid", "token"]):
        lower_sig = API_signature.lower()
        # Exclude connection/HTTP config
        if "connection" in lower_sig or "http" in lower_sig:
            if not any(send_kw in method_lower for send_kw in ["send", "post", "upload", "transmit"]):
                return False
    
    # Added: exclude data-structure push (not network)
    if method_lower == "push":
        lower_sig = API_signature.lower()
        # Exclude Page.push, IdentityObjectIntMap.push, ...
        if any(kw in lower_sig for kw in ["page.", "identityobjectintmap", "simpleintdeque", "multimap", "llist"]):
            return False
    
    # Added: exclude UI/navigation methods (local)
    if any(kw in lower_tokens for kw in ["handle", "open", "load", "process", "will", "expose"]):
        lower_sig = API_signature.lower()
        # Exclude URL handling/navigation
        if "url" in lower_sig or "uri" in lower_sig or "deeplink" in lower_sig or "intent" in lower_sig:
            if not any(send_kw in method_lower for send_kw in ["send", "post", "upload", "transmit", "submit"]):
                return False
    
    # Added: exclude response/body handlers (no send)
    if any(kw in lower_tokens for kw in ["response", "body"]):
        lower_sig = API_signature.lower()
        # Exclude openResponseBody, peekBody, ...
        if any(kw in method_lower for kw in ["open", "peek", "common", "convert", "include", "path", "took", "to", "nest", "generate"]):
            return False
    
    # Added: exclude other local operations
    lower_sig = API_signature.lower()
    # Exclude enableLogUrl, logUrl, handleAppLaunchServerSide
    if "log" in method_lower and "url" in method_lower:
        return False
    # Exclude serverSelectBottomSheet, ninePatchImageView
    if "bottomsheet" in lower_sig or "ninepatch" in lower_sig:
        return False
    # Exclude merchantUserAgreementUri, writeDocumentUri, displayImageUri, saveTakePictureTempUri, deleteDir
    if any(kw in method_lower for kw in ["agreement", "document", "display", "picture", "delete"]):
        if "uri" in lower_sig or "dir" in lower_sig:
            return False
    # Exclude getFeedbackTokenFromPrefs, maybeSchedulePingServerTask
    if "prefs" in lower_sig or "schedule" in method_lower:
        return False
    # Exclude Dagger nest methods
    if "$$nest$" in method_lower:
        return False
    
    # Added: exclude Dagger/Nest methods (DI, no data send)
    if "-$$nest$" in API_signature.lower():
        return False
    
    # Added: exclude config/setup methods (local)
    if any(kw in method_lower for kw in ["upgradeserverversion", "parseserverfromxml", "evaluateservertiming"]):
        return False
    
    # Added: exclude local push handling
    if "trackpushfullscreen" in method_lower:
        return False
    
    # Added: exclude UI/navigation methods
    if "helpandfeedbackbase" in method_lower and "helpcenter" in method_lower:
        return False
    if method_lower == "onquerytextsubmit":
        return False
    
    # Added: exclude body/response handling
    if method_lower == "writepost":
        lower_sig = API_signature.lower()
        if "jsoup" in lower_sig:
            return False
    if method_lower == "compressbody":
        return False
    
    # Added: exclude parsing methods
    if "parseadexperienceurl" in method_lower or "parsecommandurl" in method_lower:
        return False
    if method_lower == "dnsquerycallback":
        return False
    
    # Added: exclude Realm setters
    if "realmset$" in method_lower:
        return False
    
    if is_method_name_for_send_to_server(method_name):
        return True

    return False