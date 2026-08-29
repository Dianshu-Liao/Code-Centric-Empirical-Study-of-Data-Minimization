#!/usr/bin/env python3

import re

from bs4 import BeautifulSoup, NavigableString, Tag

from prepare_poligraph_document_trees import looks_like_heading, text_node


SKIP_TAGS = {"script", "style", "noscript", "svg", "canvas", "template"}
HEADING_TAGS = {f"h{level}" for level in range(1, 7)}
LIST_TAGS = {"ul", "ol"}
PARAGRAPH_TAGS = {"p", "blockquote", "pre", "dt", "dd", "figcaption"}
SECTION_TAGS = {
    "html",
    "body",
    "main",
    "article",
    "section",
    "div",
    "header",
    "footer",
    "nav",
    "aside",
    "form",
}
TABLE_CELL_TAGS = {"td", "th"}
BLOCK_TAGS = HEADING_TAGS | LIST_TAGS | PARAGRAPH_TAGS | SECTION_TAGS | {
    "table",
    "thead",
    "tbody",
    "tfoot",
    "tr",
    "li",
} | TABLE_CELL_TAGS
BULLET = re.compile(r"^(?:[-*•●▪◦‣⁃]|\(?\d+[.)]|\(?[A-Za-z][.)])\s+")
TERMINAL = re.compile(r"[.!?。！？][\"'’”)]*$")
HTML_FRAGMENT = re.compile(
    r"<(?:html|body|main|article|section|div|p|span|h[1-6]|ul|ol|li|table|tr|td|th)\b",
    re.I,
)
SENTENCE_BOUNDARY = re.compile(r"(?<=[.!?。！？])\s+")
CLAUSE_BOUNDARY = re.compile(r"(?<=[;:])\s+")
MAX_TEXT_CHARS = 1_600


def normalize(value: str) -> str:
    value = value.replace("\xa0", " ")
    value = re.sub(
        r"(?<=[A-Za-z])-[ \t]*\r?\n[ \t]*(?=[a-z])",
        "",
        value,
    )
    return " ".join(value.split())


def element_tag(element) -> str:
    return element.name.lower() if isinstance(element, Tag) and element.name else ""


def has_block_descendant(element) -> bool:
    return isinstance(element, Tag) and element.find(list(BLOCK_TAGS)) is not None


def paragraph_node(text: str) -> dict:
    return {"role": "paragraph", "children": [text_node(text)]}


def split_long_text(text: str, limit: int = MAX_TEXT_CHARS) -> list[str]:
    if len(text) <= limit:
        return [text]
    units = SENTENCE_BOUNDARY.split(text)
    if len(units) == 1:
        units = CLAUSE_BOUNDARY.split(text)
    chunks = []
    current = []
    current_length = 0
    for unit in units:
        if len(unit) > limit:
            if current:
                chunks.append(" ".join(current))
                current = []
                current_length = 0
            words = unit.split()
            word_chunk = []
            word_length = 0
            for word in words:
                if word_chunk and word_length + len(word) + 1 > limit:
                    chunks.append(" ".join(word_chunk))
                    word_chunk = []
                    word_length = 0
                word_chunk.append(word)
                word_length += len(word) + 1
            if word_chunk:
                chunks.append(" ".join(word_chunk))
            continue
        if current and current_length + len(unit) + 1 > limit:
            chunks.append(" ".join(current))
            current = []
            current_length = 0
        current.append(unit)
        current_length += len(unit) + 1
    if current:
        chunks.append(" ".join(current))
    return chunks


def paragraph_nodes(text: str) -> list[dict]:
    return [paragraph_node(chunk) for chunk in split_long_text(text)]


def direct_inline_text(element) -> str:
    parts = []
    for child in element.children:
        if isinstance(child, NavigableString):
            parts.append(str(child))
            continue
        tag = element_tag(child)
        if (
            tag not in BLOCK_TAGS
            and tag not in SKIP_TAGS
            and not has_block_descendant(child)
        ):
            parts.append(child.get_text(" ", strip=True))
    return normalize(" ".join(parts))


def convert_list(element) -> dict | None:
    children = []
    for item in element.find_all("li", recursive=False):
        item_children = []
        inline_text = direct_inline_text(item)
        if inline_text:
            item_children.extend(paragraph_nodes(inline_text))
        for child in item.find_all(recursive=False):
            tag = element_tag(child)
            if tag in LIST_TAGS:
                nested = convert_list(child)
                if nested:
                    item_children.append(nested)
            elif tag in BLOCK_TAGS and tag != "li":
                item_children.extend(convert_element(child))
        if item_children:
            children.append({"role": "listitem", "children": item_children})
    return {"role": "list", "children": children} if children else None


def convert_container(element) -> list[dict]:
    nodes = []
    inline_buffer = []

    def flush_inline() -> None:
        text = normalize(" ".join(inline_buffer))
        inline_buffer.clear()
        if text:
            nodes.extend(paragraph_nodes(text))

    for child in element.children:
        if isinstance(child, NavigableString):
            inline_buffer.append(str(child))
            continue
        tag = element_tag(child)
        if tag in SKIP_TAGS:
            continue
        if tag in BLOCK_TAGS or has_block_descendant(child):
            flush_inline()
            nodes.extend(convert_element(child))
        else:
            inline_buffer.append(child.get_text(" ", strip=True))
    flush_inline()
    return nodes


def convert_element(element) -> list[dict]:
    tag = element_tag(element)
    if not tag or tag in SKIP_TAGS:
        return []
    if tag in HEADING_TAGS:
        text = normalize(element.get_text(" ", strip=True))
        if not text:
            return []
        return [
            {
                "role": "heading",
                "level": int(tag[1]),
                "children": [text_node(text)],
            }
        ]
    if tag in LIST_TAGS:
        node = convert_list(element)
        return [node] if node else []
    if tag in PARAGRAPH_TAGS or tag in TABLE_CELL_TAGS:
        if has_block_descendant(element):
            return convert_container(element)
        text = normalize(element.get_text(" ", strip=True))
        return paragraph_nodes(text) if text else []
    return convert_container(element)


def build_html_tree(raw_html: str) -> dict:
    document = BeautifulSoup(raw_html, "html.parser")
    root = document.body or document
    nodes = convert_container(root)
    return {"role": "document", "children": nodes}


def reconstruct_plain_blocks(text: str) -> list[dict]:
    nodes = []
    paragraph = []

    def flush_paragraph() -> None:
        combined = normalize(" ".join(paragraph))
        paragraph.clear()
        if combined:
            nodes.extend(paragraph_nodes(combined))

    for raw_line in text.splitlines():
        line = normalize(raw_line)
        if not line:
            flush_paragraph()
            continue
        if BULLET.match(line):
            flush_paragraph()
            nodes.append(
                {
                    "role": "list",
                    "children": [
                        {
                            "role": "listitem",
                            "children": paragraph_nodes(BULLET.sub("", line)),
                        }
                    ],
                }
            )
            continue
        if looks_like_heading(line):
            flush_paragraph()
            nodes.append(
                {"role": "heading", "level": 2, "children": [text_node(line)]}
            )
            continue
        if paragraph and TERMINAL.search(paragraph[-1]):
            flush_paragraph()
        if paragraph and re.search(r"[A-Za-z]-$", paragraph[-1]) and re.match(
            r"^[a-z]", line
        ):
            paragraph[-1] = paragraph[-1][:-1] + line
            continue
        paragraph.append(line)
    flush_paragraph()
    return nodes


def build_semantic_tree(raw_content: str, text_content: str) -> tuple[dict, str]:
    stripped = raw_content.lstrip()
    if stripped and HTML_FRAGMENT.search(stripped[:16384]):
        try:
            return build_html_tree(raw_content), "html_dom"
        except Exception:
            pass
    return {
        "role": "document",
        "children": reconstruct_plain_blocks(text_content),
    }, "plain_text_fallback"
