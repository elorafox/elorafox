package org.ironfoxoss.ironfox.updater

/** ELORAFOX: the only place updates may come from, EloraFox's own releases on GitHub. */
object EloraReleases {
  // No "..", "%" or "?" can get through, so a link can't lead out of the folder again
  private val DOWNLOAD =
    Regex("""https://github\.com/elorafox/elorafox/releases/download/v[0-9]+(\.[0-9]+)*/EloraFox-[0-9A-Za-z][0-9A-Za-z._-]*\.apk""")

  /**
   * Returns whether [url], as it stands in the update feed, is a file of one of EloraFox's releases.
   *
   * GitHub then sends the download on to its file server. [HostAllowlist] checks that step.
   */
  fun isOurs(url: String): Boolean = DOWNLOAD.matches(url)
}
