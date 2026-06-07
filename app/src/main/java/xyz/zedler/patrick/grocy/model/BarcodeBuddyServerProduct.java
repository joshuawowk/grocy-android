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
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import xyz.zedler.patrick.grocy.api.BarcodeBuddyServerApi;
import xyz.zedler.patrick.grocy.helper.DownloadHelper;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnErrorListener;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnObjectResponseListener;

/**
 * Name-only barcode lookup against the public Barcode Buddy federation server.
 * Sends the barcode and a self-generated client uuid as request headers.
 */
public class BarcodeBuddyServerProduct {

  private final static String TAG = BarcodeBuddyServerProduct.class.getSimpleName();

  public static void getProductName(
      DownloadHelper dlHelper,
      String barcode,
      OnObjectResponseListener<String> successListener,
      OnErrorListener errorListener
  ) {
    Map<String, String> headers = new HashMap<>();
    headers.put("uuid", BarcodeBuddyServerApi.getClientUuid(dlHelper.sharedPrefs));
    headers.put("barcode", barcode);
    dlHelper.getExternal(
        BarcodeBuddyServerApi.getProduct(),
        response -> {
          try {
            JSONObject jsonObject = new JSONObject(response);
            if (!"OK".equals(jsonObject.optString("Result"))) {
              errorListener.onError(null);
              return;
            }
            JSONArray foundNames = jsonObject.optJSONArray("FoundNames");
            if (foundNames == null || foundNames.length() == 0) {
              errorListener.onError(null);
              return;
            }
            String name = foundNames.optString(0);
            if (name.trim().isEmpty()) {
              errorListener.onError(null);
              return;
            }
            successListener.onResponse(name);
            if (dlHelper.debug) Log.i(dlHelper.tag, "getBarcodeBuddyServerProduct: " + name);
          } catch (JSONException e) {
            if (dlHelper.debug) Log.e(dlHelper.tag, "getBarcodeBuddyServerProduct: " + e);
            errorListener.onError(null);
          }
        },
        error -> {
          if (dlHelper.debug) Log.e(dlHelper.tag, "getBarcodeBuddyServerProduct: "
              + "can't get Barcode Buddy server product");
          errorListener.onError(error);
        },
        BarcodeBuddyServerApi.getUserAgent(dlHelper.application),
        headers
    );
  }
}
