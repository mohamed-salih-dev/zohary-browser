package com.mohamed.salih.zoharybrowser.core

/**
 * The settings screen asks for the folder picker through here.
 *
 * The picker belongs to the Activity (a plain startActivityForResult with its result handled in
 * onActivityResult), so the Compose tree never owns a launcher and a returning picker can never
 * land on a screen that is gone.
 */
object FolderPick {
    var launch: (() -> Unit)? = null
}
