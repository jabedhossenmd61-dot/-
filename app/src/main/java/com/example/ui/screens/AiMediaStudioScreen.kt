package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.AiAspectRatioOption
import com.example.ai.AiImageSizeOption
import com.example.ai.VideoAspectRatio
import com.example.core.PrintAndExportUtils
import com.example.core.tr
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.viewmodel.AiImageUiState
import com.example.ui.viewmodel.AiVideoUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiMediaStudioScreen(
    lang: String,
    imageState: AiImageUiState,
    videoState: AiVideoUiState,
    onGenerateImage: (String, AiImageSizeOption, AiAspectRatioOption) -> Unit,
    onGenerateVideo: (Bitmap, String, VideoAspectRatio) -> Unit
) {
    val context = LocalContext.current
    var tabIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PrimaryTabRow(selectedTabIndex = tabIdx) {
            Tab(
                selected = tabIdx == 0,
                onClick = { tabIdx = 0 },
                text = { Text(tr(lang, "AI ছবি তৈরি (1K/2K/4K)", "AI Image Studio")) }
            )
            Tab(
                selected = tabIdx == 1,
                onClick = { tabIdx = 1 },
                text = { Text(tr(lang, "ছবি থেকে ভিডিও", "Photo to Video")) }
            )
        }

        if (tabIdx == 0) {
            AiImageGeneratorTab(
                lang = lang,
                state = imageState,
                onGenerate = onGenerateImage,
                onShareFile = { path ->
                    PrintAndExportUtils.shareFile(context, File(path), "image/png", "Share AI Image")
                }
            )
        } else {
            AiPhotoToVideoTab(
                lang = lang,
                state = videoState,
                onGenerate = onGenerateVideo,
                onShareVideo = { file ->
                    PrintAndExportUtils.shareFile(context, file, "video/mp4", "Share Promo Video")
                }
            )
        }
    }
}

@Composable
private fun AiImageGeneratorTab(
    lang: String,
    state: AiImageUiState,
    onGenerate: (String, AiImageSizeOption, AiAspectRatioOption) -> Unit,
    onShareFile: (String) -> Unit
) {
    var prompt by remember { mutableStateOf("") }
    var selectedSize by remember { mutableStateOf(AiImageSizeOption.K1) }
    var selectedAspect by remember { mutableStateOf(AiAspectRatioOption.SQUARE) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        tr(lang, "পণ্যের ছবি ও প্রোমো ব্যানার তৈরি করুন", "Generate Product & Promo Images"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text(tr(lang, "ছবির বিবরণ লিখুন...", "Describe the image to generate...")) },
                        placeholder = { Text("e.g. Studio photo of premium Bangladeshi aromatic rice bag on emerald backdrop") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("ai_image_prompt_input")
                    )

                    Text(tr(lang, "ছবির রেজোলিউশন (Image Size)", "Image Size"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiImageSizeOption.entries.forEach { size ->
                            FilterChip(
                                selected = selectedSize == size,
                                onClick = { selectedSize = size },
                                label = { Text(size.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryGreen,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("size_${size.label}")
                            )
                        }
                    }

                    Text(tr(lang, "অনুপাত (Aspect Ratio)", "Aspect Ratio"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiAspectRatioOption.entries.forEach { ratio ->
                            FilterChip(
                                selected = selectedAspect == ratio,
                                onClick = { selectedAspect = ratio },
                                label = { Text(ratio.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryGreen,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (prompt.isNotBlank()) {
                                onGenerate(prompt.trim(), selectedSize, selectedAspect)
                            }
                        },
                        enabled = prompt.isNotBlank() && state !is AiImageUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_ai_image_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr(lang, "ছবি তৈরি করুন (${selectedSize.label})", "Generate Image (${selectedSize.label})"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            when (state) {
                is AiImageUiState.Idle -> Unit
                is AiImageUiState.Loading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = LightGreen)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = PrimaryGreen)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                tr(lang, "উচ্চমানের ছবি তৈরি হচ্ছে (৩০-৬০ সেকেন্ড লাগতে পারে)...", "Synthesizing high-resolution image (30-60s)..."),
                                color = DarkGreen,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                is AiImageUiState.Success -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(
                                bitmap = state.bitmap.asImageBitmap(),
                                contentDescription = "Generated Business Image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            if (state.savedPath != null) {
                                OutlinedButton(
                                    onClick = { onShareFile(state.savedPath) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr(lang, "শেয়ার / সংরক্ষণ করুন", "Share / Save Image"))
                                }
                            }
                        }
                    }
                }
                is AiImageUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiPhotoToVideoTab(
    lang: String,
    state: AiVideoUiState,
    onGenerate: (Bitmap, String, VideoAspectRatio) -> Unit,
    onShareVideo: (File) -> Unit
) {
    val context = LocalContext.current
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf(VideoAspectRatio.LANDSCAPE_16_9) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            pickedBitmap = bmp
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        tr(lang, "পণ্যের ছবি থেকে প্রোমো ভিডিও তৈরি করুন", "Animate Product Photo into Promo Video"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pick_video_photo_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (pickedBitmap == null) tr(lang, "ছবি নির্বাচন করুন", "Upload Photo")
                            else tr(lang, "অন্য ছবি পরিবর্তন করুন", "Change Photo")
                        )
                    }

                    pickedBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Uploaded Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }

                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text(tr(lang, "অ্যানিমেশন ও প্রোমো নির্দেশনা", "Animation & Promo Prompt")) },
                        placeholder = { Text("e.g. Smooth zoom in with Eid discount offer headline") },
                        modifier = Modifier.fillMaxWidth().testTag("ai_video_prompt_input")
                    )

                    Text(tr(lang, "ভিডিও অনুপাত (Aspect Ratio)", "Video Aspect Ratio"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VideoAspectRatio.entries.forEach { ratio ->
                            FilterChip(
                                selected = aspectRatio == ratio,
                                onClick = { aspectRatio = ratio },
                                label = {
                                    Text(
                                        if (ratio == VideoAspectRatio.LANDSCAPE_16_9) "16:9 Landscape" else "9:16 Portrait"
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryGreen,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("video_ratio_${ratio.label}")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            pickedBitmap?.let { bmp ->
                                onGenerate(bmp, prompt.trim(), aspectRatio)
                            }
                        },
                        enabled = pickedBitmap != null && state !is AiVideoUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_ai_video_button")
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr(lang, "ভিডিও তৈরি করুন (${aspectRatio.label})", "Generate Video (${aspectRatio.label})"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            when (state) {
                is AiVideoUiState.Idle -> Unit
                is AiVideoUiState.Loading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = LightGreen)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = PrimaryGreen)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(state.stage, color = DarkGreen, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is AiVideoUiState.Success -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("${state.plan.headline} (${state.aspectRatio.label})", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                            Text(state.plan.subtitle, style = MaterialTheme.typography.bodySmall)
                            val videoRatioFloat = if (state.aspectRatio == VideoAspectRatio.LANDSCAPE_16_9) 16f / 9f else 9f / 16f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(videoRatioFloat)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            val mc = MediaController(ctx)
                                            mc.setAnchorView(this)
                                            setMediaController(mc)
                                            setVideoPath(state.videoFile.absolutePath)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                        }
                                    },
                                    update = { vv ->
                                        vv.setVideoPath(state.videoFile.absolutePath)
                                        vv.start()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            OutlinedButton(
                                onClick = { onShareVideo(state.videoFile) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr(lang, "ভিডিও শেয়ার করুন (MP4)", "Share MP4 Video"))
                            }
                        }
                    }
                }
                is AiVideoUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
