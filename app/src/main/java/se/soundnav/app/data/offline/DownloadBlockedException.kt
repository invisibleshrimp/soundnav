package se.soundnav.app.data.offline

class DownloadBlockedException : Exception("Waiting for Wi-Fi")

class DownloadQuotaExceededException : Exception("Storage limit reached")

class DownloadItemCancelledException : Exception()

class DownloadItemPausedException : Exception()
