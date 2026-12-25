package kekmech.ru.shared.platform

/** Shares a UTF-8 text file via the platform share sheet. Returns true if the share flow was started. */
public expect fun shareTextFile(fileName: String, mimeType: String, content: String): Boolean
