package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.OliveBronze
import com.example.ui.theme.OliveBronzeDeep
import com.example.ui.theme.OliveUmberDark
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextOnOliveSecondary

private data class OnboardingSlide(
    val headline: String,
    val subtitle: String,
    val pillTopTitle: String,
    val pillTopSub: String,
    val pillBottomTitle: String,
    val pillBottomSub: String
)

@Composable
fun WelcomeOnboardingScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                headline = "Ôn V-SAT\nThông Minh,\nBám Nguồn",
                subtitle = "Học bằng Retrieval + Derivation: tự nhớ, tự suy công thức trong 30 giây từ chính tài liệu bạn nạp.",
                pillTopTitle = "Tự suy 30 giây,",
                pillTopSub = "Mỏ neo tư duy",
                pillBottomTitle = "100% bám nguồn",
                pillBottomSub = "Không A/B/C/D"
            ),
            OnboardingSlide(
                headline = "Quy Tắc\n3-Cầu\n20 Phút",
                subtitle = "Cầu 1 phác thảo & nhớ mỏ neo, Cầu 2 làm 3 câu nén từ nguồn, Cầu 3 ghi nhật ký lỗi 1 dòng.",
                pillTopTitle = "Rổ Đỏ • 1–3 ngày,",
                pillTopSub = "Lặp lại ngắt quãng",
                pillBottomTitle = "Rổ Xanh 14–21 ngày",
                pillBottomSub = "Qua bẫy mới lên rổ"
            ),
            OnboardingSlide(
                headline = "Chụp Ảnh\nTrang Vở,\nGắn Thẻ",
                subtitle = "CameraX + OCR/Vision bóc tách nguyên văn công thức và lưu ảnh crop để đối chiếu mọi lúc.",
                pillTopTitle = "Trích nguyên văn,",
                pillTopSub = "Gắn sourceRef rõ",
                pillBottomTitle = "Pill & Khóa màn hình",
                pillBottomSub = "Giữ nguyên hình nền"
            )
        )
    }

    var page by remember { mutableIntStateOf(0) }
    val slide = slides[page]
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_notebook) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OliveUmberDark)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_notebook,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OliveBronze.copy(alpha = 0.72f),
                            OliveBronzeDeep.copy(alpha = 0.80f),
                            OliveUmberDark.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = GlassCardFill,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(enabled = page > 0) { page-- }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Trước",
                                tint = if (page > 0) PureWhite else PureWhite.copy(alpha = 0.35f)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = PureWhite,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                if (page < slides.lastIndex) page++ else onGetStarted()
                            }
                            .testTag("onboarding_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Tiếp",
                                tint = PureBlack
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassCardFill,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(slides.size) { i ->
                            val active = i == page
                            Box(
                                modifier = Modifier
                                    .size(if (active) 9.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) PureWhite else PureWhite.copy(alpha = 0.4f))
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(40.dp),
                        color = PureWhite,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .rotate(-10f)
                            .shadow(16.dp, RoundedCornerShape(40.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 22.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PeachChampagne.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = PureBlack,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(slide.pillTopTitle, style = MaterialTheme.typography.titleSmall, color = PureBlack, fontWeight = FontWeight.SemiBold)
                                Text(slide.pillTopSub, style = MaterialTheme.typography.bodySmall, color = Color(0xFF4F4A3C))
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(40.dp),
                        color = Color(0xFF6B6249).copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .rotate(10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 22.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(slide.pillBottomTitle, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.Medium)
                                Text(slide.pillBottomSub, style = MaterialTheme.typography.bodySmall, color = TextOnOliveSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PureBlack.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (page == 0) Icons.Outlined.VerifiedUser else Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = PeachChampagne,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = slide.headline,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureWhite
                )
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextOnOliveSecondary
                )

                Spacer(Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(40.dp),
                    color = GlassCardFill,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                        .clickable { onGetStarted() }
                        .testTag("onboarding_get_started_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Bắt đầu ngay",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "› › ›",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite.copy(alpha = 0.65f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = PureWhite,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Vào ứng dụng",
                                    tint = PureBlack,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
