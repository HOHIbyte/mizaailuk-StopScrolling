package com.mizaailuk.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizaailuk.app.data.AppLang
import com.mizaailuk.app.data.DonateConfig
import com.mizaailuk.app.data.SupportTreat

@Composable
private fun HkIcedMilkTeaIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(56.dp)) {
        val sx = size.width / 64f
        val sy = size.height / 64f

        val straw = Path().apply {
            moveTo(38f * sx, 6f * sy)
            lineTo(43f * sx, 6f * sy)
            lineTo(37f * sx, 52f * sy)
            lineTo(33f * sx, 52f * sy)
            close()
        }
        drawPath(straw, color = Color(0xFFE05A47))

        val teaPath = Path().apply {
            moveTo(17f * sx, 16f * sy)
            lineTo(47f * sx, 16f * sy)
            lineTo(43f * sx, 57f * sy)
            lineTo(21f * sx, 57f * sy)
            close()
        }
        drawPath(teaPath, color = Color(0xFFC97B3A))

        val lowerTea = Path().apply {
            moveTo(19f * sx, 35f * sy)
            lineTo(45f * sx, 35f * sy)
            lineTo(43f * sx, 57f * sy)
            lineTo(21f * sx, 57f * sy)
            close()
        }
        drawPath(lowerTea, color = Color(0x66A85D24))

        rotate(-10f, pivot = Offset(25.5f * sx, 25f * sy)) {
            drawRoundRect(
                color = Color(0xCCF3FAFC),
                topLeft = Offset(21f * sx, 21f * sy),
                size = Size(9f * sx, 8f * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy)
            )
        }
        rotate(12f, pivot = Offset(37.5f * sx, 26f * sy)) {
            drawRoundRect(
                color = Color(0xBFF3FAFC),
                topLeft = Offset(33f * sx, 22f * sy),
                size = Size(9f * sx, 8f * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy)
            )
        }
        rotate(6f, pivot = Offset(30f * sx, 32.5f * sy)) {
            drawRoundRect(
                color = Color(0x99F3FAFC),
                topLeft = Offset(26f * sx, 29f * sy),
                size = Size(8.5f * sx, 7.5f * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy)
            )
        }

        val glassOutline = Path().apply {
            moveTo(16f * sx, 14f * sy)
            lineTo(48f * sx, 14f * sy)
            lineTo(43.5f * sx, 59f * sy)
            lineTo(20.5f * sx, 59f * sy)
            close()
        }
        drawPath(glassOutline, color = Color(0xFFDCE6EA), style = Stroke(width = 2.2f * sx))

        drawLine(
            color = Color(0x66FFFFFF),
            start = Offset(21f * sx, 20f * sy),
            end = Offset(23.5f * sx, 53f * sy),
            strokeWidth = 2.2f * sx,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SupportTreatDialog(
    lang: AppLang,
    treat: SupportTreat,
    colors: MiZaiLukColors,
    onReroll: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEn = lang == AppLang.EN

    fun openLink(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, if (isEn) "Unable to open link" else "無法打開連結", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (treat.customIcon == "hk-milktea") {
                    HkIcedMilkTeaIcon()
                } else {
                    Text(treat.emoji, fontSize = 40.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(treat.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(treat.note, fontSize = 13.sp, textAlign = TextAlign.Center, color = colors.subtext)
                TextButton(onClick = onReroll) {
                    Text(
                        when (lang) {
                            AppLang.EN -> "🎲 Roll Another Treat"
                            AppLang.ZH_TW -> "🎲 換別樣請"
                            AppLang.ZH_HK -> "🎲 換第樣嘢請"
                        }
                    )
                }
                HorizontalDivider()
                Text(
                    when (lang) {
                        AppLang.EN -> "100% free & ad-free. Treat the dev if this helped you scroll less!"
                        AppLang.ZH_TW -> "覺得幫到你戒短片？請開發者喝杯茶，支持無廣告工具繼續更新！"
                        AppLang.ZH_HK -> "覺得幫到你戒短片？請開發者飲杯茶，支持無廣告工具繼續更新！"
                    },
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = colors.subtext
                )
                Button(
                    onClick = { openLink(DonateConfig.BUY_ME_A_COFFEE_URL) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text(if (isEn) "Buy Me a Coffee (Card / Pay)" else "Buy Me a Coffee（信用卡 / Apple Pay）", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { openLink(DonateConfig.KOFI_URL) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEn) "Support on Ko-fi" else "Ko-fi 打賞（信用卡 / Apple Pay）", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { openLink(DonateConfig.PAYME_URL) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEn) "PayMe (HK Zero-Fee)" else "PayMe 過數（香港零手續費）", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = {
                        if (DonateConfig.isPlaceholderFps()) {
                            Toast.makeText(
                                context,
                                when (lang) {
                                    AppLang.EN -> "404: Tipping is not active yet—no accidental transfers!"
                                    AppLang.ZH_TW -> "404：尚未開放收款，放心不會轉錯帳！"
                                    AppLang.ZH_HK -> "404：暫未開放收款，放心唔會過錯數！"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("FPS ID", DonateConfig.FPS_ID))
                            Toast.makeText(
                                context,
                                if (isEn) "FPS ID copied! Thank you!" else "已複製 FPS 轉數快帳號，多謝支持！",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isEn) "FPS: ${DonateConfig.FPS_ID}" else "複製 FPS 轉數快（${DonateConfig.FPS_ID}）",
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isEn) "Close" else "關閉") }
        }
    )
}
