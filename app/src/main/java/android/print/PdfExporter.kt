package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import java.io.File

// Lives in the android.print package on purpose: Android's layout/write
// callbacks can only be created from inside that package.
class PdfExporter(
    private val adapter: PrintDocumentAdapter,
    private val attributes: PrintAttributes
) {
    fun export(file: File, onDone: (Boolean) -> Unit) {
        try {
            adapter.onStart()
            adapter.onLayout(null, attributes, CancellationSignal(),
                object : PrintDocumentAdapter.LayoutResultCallback() {
                    override fun onLayoutFinished(info: PrintDocumentInfo, changed: Boolean) {
                        try {
                            val fd = ParcelFileDescriptor.open(
                                file,
                                ParcelFileDescriptor.MODE_READ_WRITE or
                                    ParcelFileDescriptor.MODE_CREATE or
                                    ParcelFileDescriptor.MODE_TRUNCATE
                            )
                            adapter.onWrite(arrayOf(PageRange.ALL_PAGES), fd, CancellationSignal(),
                                object : PrintDocumentAdapter.WriteResultCallback() {
                                    override fun onWriteFinished(pages: Array<PageRange>) {
                                        try { fd.close() } catch (e: Exception) {}
                                        adapter.onFinish()
                                        onDone(true)
                                    }
                                    override fun onWriteFailed(error: CharSequence?) {
                                        try { fd.close() } catch (e: Exception) {}
                                        adapter.onFinish()
                                        onDone(false)
                                    }
                                })
                        } catch (e: Exception) {
                            onDone(false)
                        }
                    }
                    override fun onLayoutFailed(error: CharSequence?) {
                        onDone(false)
                    }
                }, null)
        } catch (e: Exception) {
            onDone(false)
        }
    }
}
