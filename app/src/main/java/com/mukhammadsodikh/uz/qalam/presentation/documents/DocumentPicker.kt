package com.mukhammadsodikh.uz.qalam.presentation.documents

import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts

internal fun Intent.startAtDownloads(): Intent =
    putExtra(
        android.provider.DocumentsContract.EXTRA_INITIAL_URI,
        android.provider.DocumentsContract.buildRootUri(
            "com.android.providers.downloads.documents",
            "downloads",
        ),
    )

class DocumentPicker : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: android.content.Context, input: Array<String>): Intent =
        super.createIntent(context, input).startAtDownloads()
}
