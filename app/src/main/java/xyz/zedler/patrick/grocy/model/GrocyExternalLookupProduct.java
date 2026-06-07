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

package xyz.zedler.patrick.grocy.model;

import android.util.Log;
import org.json.JSONException;
import org.json.JSONObject;
import xyz.zedler.patrick.grocy.helper.DownloadHelper;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnErrorListener;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnObjectResponseListener;

/**
 * Final fallback that defers to the Grocy server's own external barcode lookup
 * (GET /api/stock/barcodes/external-lookup/{barcode}?add=false). This uses whatever
 * STOCK_BARCODE_LOOKUP_PLUGIN is configured server-side, so any provider chain set
 * up on the server (Open Food Facts, a custom plugin, etc.) is reused by the app.
 * The endpoint returns a flat product object whose top-level "name" is used.
 */
public class GrocyExternalLookupProduct {

  private final static String TAG = GrocyExternalLookupProduct.class.getSimpleName();

  public static void getProductName(
      DownloadHelper dlHelper,
      String barcode,
      OnObjectResponseListener<String> successListener,
      OnErrorListener errorListener
  ) {
    dlHelper.get(
        dlHelper.grocyApi.getStockBarcodeExternalLookup(barcode),
        response -> {
          try {
            if (response == null || response.trim().isEmpty()
                || "null".equals(response.trim())) {
              errorListener.onError(null);
              return;
            }
            JSONObject jsonObject = new JSONObject(response);
            String name = jsonObject.optString("name");
            if (name.trim().isEmpty()) {
              errorListener.onError(null);
              return;
            }
            successListener.onResponse(name);
            if (dlHelper.debug) Log.i(dlHelper.tag, "getGrocyExternalLookupProduct: " + name);
          } catch (JSONException e) {
            if (dlHelper.debug) Log.e(dlHelper.tag, "getGrocyExternalLookupProduct: " + e);
            errorListener.onError(null);
          }
        },
        error -> {
          if (dlHelper.debug) Log.e(dlHelper.tag, "getGrocyExternalLookupProduct: "
              + "can't get product from Grocy external lookup");
          errorListener.onError(error);
        }
    );
  }
}
