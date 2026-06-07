/*
 * This file is part of Grocy Android.
 *
 * Grocy Android is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Grocy Android is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Grocy Android. If not, see http://www.gnu.org/licenses/.
 *
 * Copyright (c) 2020-2024 by Patrick Zedler and Dominic Zedler
 * Copyright (c) 2024-2026 by Patrick Zedler
 * Copyright (c) 2026 by Joshua Wowk (multi-provider barcode lookup)
 */

package xyz.zedler.patrick.grocy.api;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;
import xyz.zedler.patrick.grocy.BuildConfig;
import xyz.zedler.patrick.grocy.Constants;
import xyz.zedler.patrick.grocy.R;

/**
 * Lookup against the public, community-run Barcode Buddy federation server
 * (see Forceu/barcodebuddy). The server crowd-sources barcode-to-name mappings,
 * which often covers products missing from Open Food Facts. No API key/account is
 * required; the server only expects an anonymous, self-generated client "uuid".
 */
public class BarcodeBuddyServerApi {

  private final static String TAG = BarcodeBuddyServerApi.class.getSimpleName();

  /** Public Barcode Buddy federation host (matches barcodeFederation.php HOST). */
  public final static String HOST = "https://bb.bulling-it.de";

  public static String getUserAgent(Context context) {
    return "Grocy Android - v"
        + BuildConfig.VERSION_NAME + " - "
        + context.getString(R.string.url_github);
  }

  // PRODUCT

  /**
   * Lookup endpoint. The {@code barcode} and a client {@code uuid} are passed as
   * request headers (not query params). Response shape:
   * {@code { "Result": "OK", "FoundNames": [ "..." ] } }
   */
  public static String getProduct() {
    return HOST + "/get";
  }

  /**
   * Returns a stable, anonymous client id for this install. The federation server
   * expects a "uuid" header to group/rate-limit requests; it is generated once and
   * persisted locally. No registration or personal data is involved.
   */
  public static String getClientUuid(SharedPreferences sharedPrefs) {
    String uuid = sharedPrefs.getString(Constants.PREF.BBUDDY_SERVER_UUID, null);
    if (uuid == null || uuid.isEmpty()) {
      uuid = UUID.randomUUID().toString();
      sharedPrefs.edit().putString(Constants.PREF.BBUDDY_SERVER_UUID, uuid).apply();
    }
    return uuid;
  }
}
