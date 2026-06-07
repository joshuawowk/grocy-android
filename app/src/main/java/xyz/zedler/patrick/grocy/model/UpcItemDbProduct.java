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
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import xyz.zedler.patrick.grocy.api.UpcItemDbApi;
import xyz.zedler.patrick.grocy.helper.DownloadHelper;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnErrorListener;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnObjectResponseListener;

/**
 * Name-only barcode lookup against UPCitemdb. On a hit, the success listener is
 * called with the product title; otherwise the error listener is called so the
 * caller can fall through to the next provider.
 */
public class UpcItemDbProduct {

  private final static String TAG = UpcItemDbProduct.class.getSimpleName();

  public static void getProductName(
      DownloadHelper dlHelper,
      String barcode,
      OnObjectResponseListener<String> successListener,
      OnErrorListener errorListener
  ) {
    dlHelper.getExternal(
        UpcItemDbApi.getProduct(barcode),
        response -> {
          try {
            JSONObject jsonObject = new JSONObject(response);
            if (!"OK".equals(jsonObject.optString("code"))) {
              errorListener.onError(null);
              return;
            }
            JSONArray items = jsonObject.optJSONArray("items");
            if (items == null || items.length() == 0) {
              errorListener.onError(null);
              return;
            }
            String title = items.getJSONObject(0).optString("title");
            if (title.trim().isEmpty()) {
              errorListener.onError(null);
              return;
            }
            successListener.onResponse(title);
            if (dlHelper.debug) Log.i(dlHelper.tag, "getUpcItemDbProduct: " + title);
          } catch (JSONException e) {
            if (dlHelper.debug) Log.e(dlHelper.tag, "getUpcItemDbProduct: " + e);
            errorListener.onError(null);
          }
        },
        error -> {
          if (dlHelper.debug) Log.e(dlHelper.tag, "getUpcItemDbProduct: "
              + "can't get UPCitemdb product");
          errorListener.onError(error);
        },
        UpcItemDbApi.getUserAgent(dlHelper.application),
        null
    );
  }
}
