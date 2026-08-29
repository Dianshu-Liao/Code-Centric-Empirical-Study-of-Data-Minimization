package com.example.fileimportlogger;

import java.io.PrintWriter;
import java.io.StringWriter;

public final class LogUtils {
    private LogUtils() {}

    public static String stackTraceToString(Throwable t) {
        if (t == null) return "";
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        t.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }
}
