package dev.legendtuner.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.legendtuner.app.AppState
import dev.legendtuner.app.ui.theme.Amber
import dev.legendtuner.app.ui.theme.Dim
import dev.legendtuner.app.ui.theme.Ink
import dev.legendtuner.app.ui.theme.Lime
import dev.legendtuner.app.ui.theme.Line
import dev.legendtuner.app.ui.theme.Muted
import dev.legendtuner.app.ui.theme.Red
import dev.legendtuner.app.ui.theme.Surface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RawXmlScreen(
    state: AppState,
    onTextChange: (String) -> Unit,
    onApply: () -> Unit,
    onSave: () -> Unit,
    onReload: () -> Unit,
    onOpenAccess: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            // The keyboard shrinks the editor instead of covering the XML; the
            // nested-scroll modifier keeps the caret visible while typing.
            .imePadding()
            .imeNestedScroll()
    ) {
        PageHeader(
            crumb = "Config Tuner / Raw XML",
            title = "Raw XML",
            subtitle = "The complete preferences registry — unknown keys preserved",
            mode = state.accessMode,
            onSettings = onOpenAccess,
            actions = {
                GhostButton("Reload", onReload)
                LegendButton("Apply to draft", onApply, enabled = !state.saving && !state.restoring && !state.connecting)
                LegendButton("Save", onSave, enabled = !state.saving && !state.restoring && !state.connecting)
            }
        )
        Spacer(Modifier.height(14.dp))
        if (state.rawError != null) {
            Surface(
                color = Red.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Red.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "XML error: ${state.rawError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFB4AE),
                    modifier = Modifier.padding(11.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier.fillMaxWidth().weight(1f),
            verticalAlignment = androidx.compose.ui.Alignment.Top
        ) {
            Surface(
                color = Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxSize()
            ) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                    ) {
                        Text(
                            "preferences · UTF-8",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Dim
                        )
                        Text(
                            "${state.rawXml.length} chars",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Dim
                        )
                    }
                    BoxWithConstraints(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF0A0C09))
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        // A11Y-FS-3: registry lines are identifiers and attribute values with no
                        // spaces in them, so Compose's word wrap has nowhere to break except inside
                        // the token once font_scale 2.0 widens the 11sp monospace grid past the
                        // editor width ("...integer\">1</" then "value>"), and the indentation that
                        // carries the document's column structure collapses with it. Measuring the
                        // field against an unbounded width instead — a horizontal scroll container
                        // sized to the widest line — keeps every line on one visual row at any font
                        // scale: nothing wraps, indent columns stay aligned, and the editor scrolls
                        // on both axes (the vertical scroll is still BasicTextField's own, so the
                        // caret stays reachable while typing). The XML string is untouched.
                        val horizontalScroll = rememberScrollState()
                        val viewportWidth = maxWidth
                        Row(
                            Modifier
                                .fillMaxSize()
                                .horizontalScroll(horizontalScroll)
                        ) {
                            BasicTextField(
                                value = state.rawXml,
                                onValueChange = onTextChange,
                                // A11Y-SR-4: the field's *value* is the whole preferences file (24,014
                                // characters for Alien: Isolation), and a bare BasicTextField exports no
                                // name, so TalkBack started reading the document as soon as focus landed
                                // on it. Publishing a short contentDescription gives the node a name; the
                                // text stays on the node as the editable value, so the document is still
                                // reachable for editing, text selection and copy, and is spoken only when
                                // the user navigates into it. Role is left implicit: BasicTextField already
                                // exports class=android.widget.EditText, which is what makes TalkBack say
                                // "edit box" — declaring a Compose Role here would replace that class.
                                modifier = Modifier
                                    // min = the container width so a short document still fills the
                                    // editor and a tap anywhere in it lands on the field.
                                    .widthIn(min = viewportWidth)
                                    .fillMaxHeight()
                                    .semantics { contentDescription = "Preferences XML" },
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 17.sp,
                                    color = Ink
                                ),
                                cursorBrush = SolidColor(Lime)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Edits are parsed and validated before they replace the draft. Save still writes to the game file; use Backups if you need to roll back.",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
            color = Dim,
            modifier = Modifier.padding(bottom = 12.dp)
        )
    }
}
