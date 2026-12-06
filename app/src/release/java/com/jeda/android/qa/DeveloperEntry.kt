package com.jeda.android.qa

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jeda.android.data.remote.BackendConfig
import com.jeda.android.ui.customer.CustomerPreview

// Release binds no developer workspace and compiles no debug implementation.
@Composable internal fun DeveloperEntry(modifier: Modifier, back: () -> Unit, saveAccountEndpoint: (BackendConfig) -> Unit, enter: (CustomerPreview) -> Unit) = Unit
