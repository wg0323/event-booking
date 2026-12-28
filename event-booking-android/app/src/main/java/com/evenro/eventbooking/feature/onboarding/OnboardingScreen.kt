package com.evenro.eventbooking.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

data class OnboardingSlide(
    val imageRes: Int,
    val chipRes: Int,
    val titleRes: Int,
    val descRes: Int,
)

val onboardingSlides: List<OnboardingSlide> = listOf(
    OnboardingSlide(
        imageRes = R.drawable.event_music_festival,
        chipRes = R.string.onb_chip_1,
        titleRes = R.string.onb_title_1,
        descRes = R.string.onb_desc_1,
    ),
    OnboardingSlide(
        imageRes = R.drawable.event_design_meetup,
        chipRes = R.string.onb_chip_2,
        titleRes = R.string.onb_title_2,
        descRes = R.string.onb_desc_2,
    ),
    OnboardingSlide(
        imageRes = R.drawable.event_art_exhibition,
        chipRes = R.string.onb_chip_3,
        titleRes = R.string.onb_title_3,
        descRes = R.string.onb_desc_3,
    ),
)

/** 3 页引导（可跳过）。 */
@Composable
fun OnboardingScreen(
    step: Int,
    onStepChange: (Int) -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeStep = step.coerceIn(0, onboardingSlides.lastIndex)
    val slide = onboardingSlides[safeStep]
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvenroColors.Surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(336.dp)
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(EvenroColors.InkSoft),
        ) {
            Image(
                painter = painterResource(slide.imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x75101218),
                                Color(0x0A101218),
                                Color(0x61101218),
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 24.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(EvenroColors.Glass)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_event_fill),
                    contentDescription = null,
                    tint = EvenroColors.Primary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(slide.chipRes),
                    color = EvenroColors.Ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.onb_counter, safeStep + 1),
                style = EvenroType.Kicker,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(slide.titleRes),
                style = EvenroType.OnboardingTitle,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(slide.descRes),
                style = EvenroType.Body,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                onboardingSlides.indices.forEach { index ->
                    val active = index == safeStep
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .widthIn(min = if (active) 20.dp else 6.dp, max = if (active) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) EvenroColors.Primary else EvenroColors.LineStrong),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 22.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                androidx.compose.material3.Surface(
                    onClick = onSkip,
                    color = Color.Transparent,
                    contentColor = EvenroColors.TextSecondary,
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    )
                }
                EvenroButton(
                    text = stringResource(if (safeStep == onboardingSlides.lastIndex) R.string.onb_start else R.string.action_next),
                    onClick = {
                        if (safeStep < onboardingSlides.lastIndex) {
                            onStepChange(safeStep + 1)
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier.widthIn(min = 112.dp),
                )
            }
        }
    }
}
