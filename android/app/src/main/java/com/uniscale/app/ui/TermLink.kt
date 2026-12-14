package com.uniscale.app.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit

/** A web search for a medical term. Only the term is sent, never the reading. */
internal fun termSearchUrl(query: String): String =
    "https://www.google.com/search?q=" + java.net.URLEncoder.encode(query, "UTF-8")

/** Appends [term] as an underlined link that opens a web search for [query] in the browser. */
internal fun AnnotatedString.Builder.appendTerm(term: String, query: String = term) {
    withLink(LinkAnnotation.Url(termSearchUrl(query), TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)))) {
        append(term)
    }
}

@Composable
internal fun TermText(term: String, query: String, fontSize: TextUnit, color: Color) {
    Text(buildAnnotatedString { appendTerm(term, query) }, fontSize = fontSize, color = color)
}
