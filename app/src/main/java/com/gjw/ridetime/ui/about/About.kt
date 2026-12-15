package com.gjw.ridetime.ui.about

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gjw.ridetime.BuildConfig
import com.gjw.ridetime.R

@Composable
fun About(open: (String) -> Unit) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.intro))
        Text(stringResource(R.string.disclaimer))
        TextButton({ open("https://github.com/Simiely/meituan-bike-reminder") }) {
            Text(stringResource(R.string.reference))
        }
        Text(stringResource(R.string.protobuf))
        TextButton({ open("https://www.apache.org/licenses/LICENSE-2.0") }) {
            Text(stringResource(R.string.license))
        }
    }
}
