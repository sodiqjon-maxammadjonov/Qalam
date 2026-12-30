package com.mukhammadsodikh.uz.qalam.presentation.documents

import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.*

fun imageRequest() = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
