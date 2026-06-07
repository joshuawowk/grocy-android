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
import xyz.zedler.patrick.grocy.BuildConfig;
import xyz.zedler.patrick.grocy.R;

/**
 * UPCitemdb (https://www.upcitemdb.com) barcode lookup. Uses the free "trial"
 * endpoint, which needs no API key but is rate-limited (~100 requests/day per IP).
 * Mainly useful for US/retail products that are not present in Open Food Facts.
 */
public class UpcItemDbApi {

  private final static String TAG = UpcItemDbApi.class.getSimpleName();

  public static String getUserAgent(Context context) {
    return "Grocy Android - v"
        + BuildConfig.VERSION_NAME + " - "
        + context.getString(R.string.url_github);
  }

  // PRODUCT

  /**
   * Returns the trial lookup URL for a barcode.
   * Response shape: {@code { "code": "OK", "items": [ { "title": "..." } ] } }
   */
  public static String getProduct(String barcode) {
    return "https://api.upcitemdb.com/prod/trial/lookup?upc=" + barcode;
  }
}
