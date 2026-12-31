package com.mohamed.salih.zoharybrowser.core

import android.content.Intent
import android.net.Uri

/**
 * Bridge between a page's file input and the activity's system picker.
 *
 * The WebView asks for a picker from inside [BrowserEngine], which has no activity to launch
 * one from. The activity registers its launcher once and puts it here, the same way FolderPick
 * works for the download folder.
 */
object FilePick {
    /** Set by MainActivity: opens the system picker for the given intent. */
    var launch: ((Intent) -> Unit)? = null

    /** Set while a file input is waiting: hands the chosen URIs back to the WebView. */
    var deliver: ((Array<Uri>?) -> Unit)? = null
}
