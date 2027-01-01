package fyi.punkdev.jfc

import android.util.Log

/** The app's log. Entries hold an action, a reason and a length, never what was read or copied. */
object Journal {
    private const val TAG = "JFC"

    fun note(entry: String) {
        Log.i(TAG, entry)
    }

    fun warn(entry: String) {
        Log.w(TAG, entry)
    }
}
