package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.Bucket
import com.example.data.model.StudyCardEntity
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketRed
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DynamicIslandPill(
    card: StudyCardEntity,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDismiss: () -> Unit,
    onNextCard: () -> Unit,
    onAnswerResult: (Boolean) -> Unit,
    onOpenCitation: (StudyCardEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val bucketColor = when (card.parsedBucket) {
        Bucket.RED -> BucketRed
        Bucket.YELLOW -> PeachChampagne
        Bucket.GREEN -> BucketGreen
    }

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(expanded) {
                detectDragGestures(
                    onDragEnd = {
                        if (offsetY < -140f || abs(offsetX) > 280f) {
                            onDismiss()
                        }
                        offsetX = 0f
                        offsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                )
            }
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pill_expand_transition"
        ) { isExpanded ->
            if (!isExpanded) {
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    color = PureBlack,
                    border = BorderStroke(1.dp, PeachChampagne.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .shadow(14.dp, RoundedCornerShape(34.dp))
                        .clickable { onToggleExpand() }
                        .testTag("floating_pill_collapsed")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(bucketColor))
                        Icon(Icons.Outlined.Anchor, contentDescription = null, tint = PeachChampagne, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${card.parsedQuestionType.displayLabel} • ${card.topic}",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 196.dp)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Tắt pill",
                            tint = PureWhite.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp).clickable { onDismiss() }
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = PureBlack,
                    border = BorderStroke(1.dp, PeachChampagne.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .shadow(18.dp, RoundedCornerShape(28.dp))
                        .testTag("floating_pill_expanded")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(bucketColor))
                                Text("PILL ÔN NHANH • KÉO / VUỐT ĐỂ TẮT", style = MaterialTheme.typography.labelSmall, color = PeachChampagne)
                            }
                            Row {
                                IconButton(onClick = onNextCard, modifier = Modifier.testTag("pill_next_button")) {
                                    Icon(Icons.Outlined.SkipNext, contentDescription = "Câu tiếp", tint = PureWhite, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = onToggleExpand) {
                                    Icon(Icons.Outlined.UnfoldLess, contentDescription = "Thu gọn", tint = PureWhite, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = onDismiss, modifier = Modifier.testTag("pill_close_button")) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Đóng pill", tint = PureWhite, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        QuestionCard(
                            card = card,
                            onResult = onAnswerResult,
                            onOpenCitation = onOpenCitation,
                            compact = true
                        )
                    }
                }
            }
        }
    }
}
