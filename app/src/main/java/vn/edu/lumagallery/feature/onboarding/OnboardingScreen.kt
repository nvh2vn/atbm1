package vn.edu.lumagallery.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.PrimaryButton

/** Onboarding và xin quyền (S-01). Trạng thái từ chối chuyển nút thành "Mở Cài đặt". */
@Composable
fun OnboardingScreen(permanentlyDenied: Boolean, onAllow: () -> Unit, onOpenSettings: () -> Unit) {
    val c = Luma.colors
    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 32.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(200.dp, 170.dp)) {
                val tints = listOf(Color(0xFF7FD6C8), Color(0xFFB6C8F0), Color(0xFFF2C9A0))
                for (k in 0..2) {
                    Box(
                        Modifier.offset(x = (k * 30).dp, y = (k * 22).dp).size(130.dp, 104.dp).rotate((k - 1) * 8f)
                            .clip(RoundedCornerShape(18.dp)).background(tints[k]),
                    )
                }
            }
        }
        Text("Ảnh của bạn,\ngọn gàng.", style = LumaType.displayTitle, color = c.onBg)
        Text(
            if (permanentlyDenied) "Luma cần quyền đọc ảnh để hiển thị thư viện. Hãy bật quyền trong Cài đặt của hệ thống."
            else "Luma chỉ đọc ảnh trên máy để hiển thị. Không tải lên đâu cả, không cần tài khoản.",
            style = LumaType.body, color = c.onBgMuted, modifier = Modifier.padding(top = 10.dp),
        )
        PrimaryButton(
            if (permanentlyDenied) "Mở Cài đặt" else "Cho phép truy cập ảnh",
            if (permanentlyDenied) onOpenSettings else onAllow,
            Modifier.fillMaxWidth().padding(top = 28.dp),
        )
    }
}
