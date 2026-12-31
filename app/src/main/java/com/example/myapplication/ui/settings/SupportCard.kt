package com.prashantsachan.postureguard.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.prashantsachan.postureguard.R

private const val SUPPORT_URL = "https://buymeacoffee.com/prashantsachan"

private val CoffeeYellow = Color(0xFFFFDD00)
private val CoffeeInk = Color(0xFF0D0C22)

/** Optional donation link. It opens in the browser, so the app itself needs no internet access. */
@Composable
internal fun SupportCard() {
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Support Posture Guard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "The app is free, with no ads or tracking. If it helps you, you can buy me a coffee.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            // Scanners need a light margin around the code, including in dark mode
            Surface(shape = RoundedCornerShape(14.dp), color = Color.White) {
                Image(
                    painter = painterResource(R.drawable.bmc_qr),
                    contentDescription = "QR code for buymeacoffee.com/prashantsachan",
                    modifier = Modifier.padding(14.dp).size(180.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Scan with another device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            Button(
                onClick = { openSupportPage(context) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoffeeYellow,
                    contentColor = CoffeeInk
                )
            ) {
                Text("☕  Buy me a coffee", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun openSupportPage(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_URL)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No browser found. Visit $SUPPORT_URL", Toast.LENGTH_LONG).show()
    }
}
