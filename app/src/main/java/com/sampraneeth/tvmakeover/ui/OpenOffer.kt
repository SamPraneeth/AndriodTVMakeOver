package com.sampraneeth.tvmakeover.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.sampraneeth.tvmakeover.core.DeepLinks
import com.sampraneeth.tvmakeover.core.Providers
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.core.WatchOffer
import com.sampraneeth.tvmakeover.data.CatalogRepository
import com.sampraneeth.tvmakeover.system.MyLanguage
import com.sampraneeth.tvmakeover.system.SystemActions
import kotlinx.coroutines.launch

val LocalCatalog = staticCompositionLocalOf<CatalogRepository?> { null }

/**
 * Pressing a service: open this title inside that app when there's a link
 * (Streaming Availability API), else open the app as before.
 */
@Composable
fun rememberOfferOpener(): (Title, WatchOffer, String) -> Unit {
    val context = LocalContext.current
    val catalog = LocalCatalog.current
    val scope = rememberCoroutineScope()
    return { title, offer, region ->
        scope.launch {
            val links = catalog?.streamLinks(title).orEmpty()
            // If the service lists a dub separately, open the entry in my language.
            val link = DeepLinks.find(links, region, offer, MyLanguage.get(context))
            val pkg = Providers.forId(offer.providerId)?.packageName
            val opened = link != null && pkg != null && SystemActions.openDeepLink(context, link.link, pkg)
            if (!opened) openApp(context, offer)
        }
    }
}

/** Opens the service's app when it's on the TV; says so when it isn't. */
fun openApp(context: Context, offer: WatchOffer) {
    val pkg = Providers.forId(offer.providerId)?.packageName
    if (pkg == null || !SystemActions.launchApp(context, pkg, quiet = true)) {
        Toast.makeText(context, "${offer.providerName} isn't installed on this TV", Toast.LENGTH_SHORT).show()
    }
}
