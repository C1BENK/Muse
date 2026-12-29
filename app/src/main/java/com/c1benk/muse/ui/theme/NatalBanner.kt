package com.c1benk.muse.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.c1benk.muse.R

/** Spanduk di atas Beranda, hanya selama tema Natal aktif. */
@Composable
fun NatalBanner() {
    if (LocalMuseTheme.current?.id?.startsWith("natal") != true) {
        // Tetap ada satu elemen supaya item daftar tidak kosong tanpa ukuran.
        Box(Modifier)
        return
    }
    Image(
        painterResource(R.drawable.natal_banner),
        contentDescription = "Selamat Natal dan Tahun Baru",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .aspectRatio(2f)
            .clip(RoundedCornerShape(18.dp)),
    )
}
