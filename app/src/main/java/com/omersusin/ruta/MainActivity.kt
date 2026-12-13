package com.omersusin.ruta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RutaTheme {
                RutaHomePlaceholder()
            }
        }
    }
}

/**
 * Skeleton placeholder for the locked D home screen ("Map Today"):
 * date+weather pill on top, steps headline, one thin progress line.
 * TODO(home): replace with the real D home — full-bleed MapLibre map,
 * today's route + pulsing now-dot, floating start pill, bottom sheet.
 * TODO(weather): the pill temp is sample data for now; real weather needs
 * a data source decision (candidate: Open-Meteo, no API key) and must
 * degrade silently when offline or permission is denied.
 */
@Composable
private fun RutaHomePlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = Color.White,
            shadowElevation = 2.dp,
        ) {
            Text(
                text = "12 Aralık Cumartesi · 9°",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = RutaInk,
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Ruta",
            style = MaterialTheme.typography.headlineLarge,
            color = RutaInk,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            Text(
                text = "8.412",
                style = MaterialTheme.typography.displayMedium,
                color = RutaInk,
            )
            Text(
                text = " adım",
                style = MaterialTheme.typography.bodyLarge,
                color = RutaMuted,
                modifier = Modifier.padding(top = 28.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        // TODO(home): wire to the real step service; sample data until then.
        val fraction = StepProgress.fraction(steps = 8412, goal = 10000)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50.dp))
                .background(Color(0xFFE7E7E0)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(RutaCoral),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Hedefe 1.588 kaldı · hedefin %84'ü",
            style = MaterialTheme.typography.bodyMedium,
            color = RutaMuted,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RutaHomePlaceholderPreview() {
    RutaTheme {
        RutaHomePlaceholder()
    }
}
