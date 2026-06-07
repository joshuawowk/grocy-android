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
 */

package xyz.zedler.patrick.grocy.viewmodel;

import android.app.Application;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import me.xdrop.fuzzywuzzy.FuzzySearch;
import me.xdrop.fuzzywuzzy.model.BoundExtractedResult;
import xyz.zedler.patrick.grocy.Constants;
import xyz.zedler.patrick.grocy.R;
import xyz.zedler.patrick.grocy.helper.DownloadHelper;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnErrorListener;
import xyz.zedler.patrick.grocy.helper.DownloadHelper.OnObjectResponseListener;
import xyz.zedler.patrick.grocy.model.BarcodeBuddyServerProduct;
import xyz.zedler.patrick.grocy.model.Event;
import xyz.zedler.patrick.grocy.model.GrocyExternalLookupProduct;
import xyz.zedler.patrick.grocy.model.OpenBeautyFactsProduct;
import xyz.zedler.patrick.grocy.model.OpenFoodFactsProduct;
import xyz.zedler.patrick.grocy.model.PendingProduct;
import xyz.zedler.patrick.grocy.model.UpcItemDbProduct;
import xyz.zedler.patrick.grocy.model.Product;
import xyz.zedler.patrick.grocy.repository.ChooseProductRepository;
import xyz.zedler.patrick.grocy.util.PrefsUtil;
import xyz.zedler.patrick.grocy.util.SortUtil;

public class ChooseProductViewModel extends BaseViewModel {

  private static final String TAG = ChooseProductViewModel.class.getSimpleName();

  private final SharedPreferences sharedPrefs;
  private final DownloadHelper dlHelper;
  private final ChooseProductRepository repository;

  private final MutableLiveData<Boolean> displayHelpLive;
  private final MutableLiveData<Boolean> isLoadingLive;
  private final MutableLiveData<List<Product>> displayedItemsLive;
  private final MutableLiveData<String> productNameLive;
  private final MutableLiveData<Integer> productNameErrorLive;
  private final MutableLiveData<String> offHelpText;
  private final MutableLiveData<String> createProductTextLive;
  private final MutableLiveData<String> createPendingProductTextLive;
  private final MutableLiveData<Boolean> forbidCreateProductLive;
  private final MutableLiveData<String> productNameHelperTextLive;
  private final MutableLiveData<String> existingProductsCategoryTextLive;

  private final String barcode;
  private List<Product> products;
  private final HashMap<String, Product> productHashMap;
  private List<PendingProduct> pendingProducts;
  private final HashMap<String, PendingProduct> pendingProductHashMap;
  private final boolean forbidCreateProductInitial;
  private final boolean pendingProductsActive;
  private String nameFromOnlineSource;
  private final boolean debug;

  public ChooseProductViewModel(
      @NonNull Application application,
      String barcode,
      boolean forbidCreateProduct,
      boolean pendingProductsActive
  ) {
    super(application);

    sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplication());
    debug = PrefsUtil.isDebuggingEnabled(sharedPrefs);

    displayHelpLive = new MutableLiveData<>(false);
    isLoadingLive = new MutableLiveData<>(false);
    dlHelper = new DownloadHelper(getApplication(), TAG, isLoadingLive::setValue, null);
    repository = new ChooseProductRepository(application);

    displayedItemsLive = new MutableLiveData<>();
    productNameLive = new MutableLiveData<>();
    productNameErrorLive = new MutableLiveData<>();
    offHelpText = new MutableLiveData<>();
    createProductTextLive = new MutableLiveData<>(getString(R.string.msg_create_new_product));
    createPendingProductTextLive = new MutableLiveData<>(
            getString(R.string.msg_create_new_pending_product)
    );
    forbidCreateProductLive = new MutableLiveData<>(forbidCreateProduct);
    productNameHelperTextLive = new MutableLiveData<>(
        application.getString(R.string.subtitle_barcode, barcode)
    );
    existingProductsCategoryTextLive = new MutableLiveData<>(
        getString(R.string.category_existing_products)
    );
    forbidCreateProductInitial = forbidCreateProduct;
    this.pendingProductsActive = pendingProductsActive;

    this.barcode = barcode;
    products = new ArrayList<>();
    productHashMap = new HashMap<>();
    pendingProductHashMap = new HashMap<>();
  }

  public void loadFromDatabase(boolean downloadAfterLoading) {
    repository.loadFromDatabase(data -> {
      this.products = data.getProducts();
      productHashMap.clear();
      for (Product product : products) {
        productHashMap.put(product.getName().toLowerCase(), product);
      }
      this.pendingProducts = data.getPendingProducts();
      pendingProductHashMap.clear();
      for (PendingProduct pendingProduct : this.pendingProducts) {
        pendingProductHashMap.put(pendingProduct.getName().toLowerCase(), pendingProduct);
      }
      displayItems();
      if (downloadAfterLoading) {
        downloadData(false);
      } else {
        fillProductNameIfPossible();
      }
    }, error -> onError(error, TAG));
  }

  public void downloadData(boolean forceUpdate) {
    dlHelper.updateData(
        updated -> {
          if (updated) {
            loadFromDatabase(false);
          } else {
            fillProductNameIfPossible();
          }
        },
        error -> onError(error, TAG),
        forceUpdate,
        false,
        Product.class
    );
  }

  public void displayItems() {
    String productName = productNameLive.getValue();

    if (productName == null || productName.isEmpty()) {
      SortUtil.sortProductsByName(products, true);
      if (products.size() > 30) {
        displayedItemsLive.setValue(products.subList(0, 30));
      } else {
        displayedItemsLive.setValue(products);
      }
      createProductTextLive.setValue(getString(R.string.msg_create_new_product));
      if (pendingProductsActive) {
        createPendingProductTextLive.setValue(
            getApplication().getString(R.string.msg_create_new_pending_product)
        );
      }
      if (!forbidCreateProductInitial) {
        forbidCreateProductLive.setValue(false);
      }
      existingProductsCategoryTextLive.setValue(getString(R.string.category_existing_products));
      return;
    } else if (productNameErrorLive.getValue() != null) {
      productNameErrorLive.setValue(null);
    }

    ArrayList<Product> allProducts = new ArrayList<>();
    allProducts.addAll(products);
    allProducts.addAll(pendingProducts);
    ArrayList<Product> suggestions = new ArrayList<>(30);
    List<BoundExtractedResult<Product>> results = FuzzySearch.extractTop(
            productName.toLowerCase(),
            allProducts,
            Product::getName,
            30,
            20
    );
    for (BoundExtractedResult<Product> result : results) {
      suggestions.add(result.getReferent());
    }

    displayedItemsLive.setValue(suggestions);
    createProductTextLive.setValue(
        getApplication().getString(R.string.msg_create_new_product_filled, productName)
    );
    if (pendingProductsActive) {
      createPendingProductTextLive.setValue(
          getApplication().getString(R.string.msg_create_new_pending_product_filled, productName)
      );
    }
    if (!forbidCreateProductInitial) {
      forbidCreateProductLive.setValue(
              productHashMap.containsKey(productName.toLowerCase())
                      || pendingProductHashMap.containsKey(productName.toLowerCase())
      );
    }
    existingProductsCategoryTextLive.setValue(
        getString(R.string.category_existing_products_similar)
    );
  }

  public void fillProductNameIfPossible() {
    boolean productNameFilled = productNameLive.getValue() != null
        && !productNameLive.getValue().isEmpty();
    if(isOpenFoodFactsEnabled() && !productNameFilled) {
      OpenFoodFactsProduct.getOpenFoodFactsProduct(
          dlHelper,
          barcode,
          product -> {
            productNameLive.setValue(product.getLocalizedProductName(getApplication()));
            nameFromOnlineSource = product.getLocalizedProductName(getApplication());
            offHelpText.setValue(getString(R.string.msg_product_name_off));
          },
          error -> OpenBeautyFactsProduct.getOpenBeautyFactsProduct(
              dlHelper,
              barcode,
              product -> {
                String productName = product.getLocalizedProductName(getApplication());
                if (productName != null && !productName.isEmpty()) {
                  productNameLive.setValue(productName);
                  nameFromOnlineSource = productName;
                  offHelpText.setValue(getString(R.string.msg_product_name_obf));
                } else {
                  lookupExtraProviders(R.string.msg_product_name_lookup_empty);
                }
              },
              error1 -> lookupExtraProviders(R.string.msg_product_name_lookup_error)
          )
      );
    } else if (!productNameFilled) {
      sendEvent(Event.FOCUS_INVALID_VIEWS);
    }
  }

  /**
   * Functional interface for an extra (name-only) barcode lookup provider, used to
   * build a settings-driven provider chain that runs after Open Food/Beauty Facts.
   */
  private interface ExtraLookupFn {
    void lookup(
        DownloadHelper dlHelper,
        String barcode,
        OnObjectResponseListener<String> successListener,
        OnErrorListener errorListener
    );
  }

  private static class ExtraLookupProvider {
    final ExtraLookupFn fn;
    final int helpTextRes;

    ExtraLookupProvider(ExtraLookupFn fn, int helpTextRes) {
      this.fn = fn;
      this.helpTextRes = helpTextRes;
    }
  }

  private List<ExtraLookupProvider> buildEnabledExtraProviders() {
    List<ExtraLookupProvider> providers = new ArrayList<>();
    if (sharedPrefs.getBoolean(
        Constants.SETTINGS.BEHAVIOR.LOOKUP_UPCITEMDB,
        Constants.SETTINGS_DEFAULT.BEHAVIOR.LOOKUP_UPCITEMDB)) {
      providers.add(new ExtraLookupProvider(
          UpcItemDbProduct::getProductName, R.string.msg_product_name_upcitemdb));
    }
    if (sharedPrefs.getBoolean(
        Constants.SETTINGS.BEHAVIOR.LOOKUP_BARCODE_BUDDY_SERVER,
        Constants.SETTINGS_DEFAULT.BEHAVIOR.LOOKUP_BARCODE_BUDDY_SERVER)) {
      providers.add(new ExtraLookupProvider(
          BarcodeBuddyServerProduct::getProductName, R.string.msg_product_name_bbuddy));
    }
    if (sharedPrefs.getBoolean(
        Constants.SETTINGS.BEHAVIOR.LOOKUP_GROCY_SERVER,
        Constants.SETTINGS_DEFAULT.BEHAVIOR.LOOKUP_GROCY_SERVER)) {
      providers.add(new ExtraLookupProvider(
          GrocyExternalLookupProduct::getProductName, R.string.msg_product_name_grocy_server));
    }
    return providers;
  }

  /**
   * Runs the additional barcode lookup providers (after Open Food/Beauty Facts) in
   * order until one resolves a product name. If none are enabled, shows the given
   * fallback message; if all enabled providers fail, shows a generic "not found".
   */
  private void lookupExtraProviders(int fallbackMsgIfNoneEnabled) {
    List<ExtraLookupProvider> providers = buildEnabledExtraProviders();
    if (providers.isEmpty()) {
      offHelpText.setValue(getString(fallbackMsgIfNoneEnabled));
      sendEvent(Event.FOCUS_INVALID_VIEWS);
      return;
    }
    runExtraProvider(providers, 0);
  }

  private void runExtraProvider(List<ExtraLookupProvider> providers, int index) {
    if (index >= providers.size()) {
      offHelpText.setValue(getString(R.string.msg_product_name_lookup_none));
      sendEvent(Event.FOCUS_INVALID_VIEWS);
      return;
    }
    ExtraLookupProvider provider = providers.get(index);
    provider.fn.lookup(
        dlHelper,
        barcode,
        name -> {
          if (name != null && !name.trim().isEmpty()) {
            productNameLive.setValue(name);
            nameFromOnlineSource = name;
            offHelpText.setValue(getString(provider.helpTextRes));
          } else {
            runExtraProvider(providers, index + 1);
          }
        },
        error -> runExtraProvider(providers, index + 1)
    );
  }

  public void createPendingProduct(ChooseProductRepository.CreatePendingProductListener listener) {
    String name = productNameLive.getValue();
    if (name == null || name.trim().isEmpty()) {
      productNameErrorLive.setValue(R.string.error_empty);
      return;
    }
    PendingProduct pendingProduct = new PendingProduct(name, name.equals(nameFromOnlineSource));
    repository.createPendingProduct(
            pendingProduct,
            listener,
            error -> showMessage("Could not create temporary product")
    );
  }

  @NonNull
  public MutableLiveData<List<Product>> getDisplayedItemsLive() {
    return displayedItemsLive;
  }

  public MutableLiveData<Boolean> getDisplayHelpLive() {
    return displayHelpLive;
  }

  public void toggleDisplayHelpLive() {
    displayHelpLive.setValue(displayHelpLive.getValue() == null || !displayHelpLive.getValue());
  }

  public MutableLiveData<String> getProductNameLive() {
    return productNameLive;
  }

  public MutableLiveData<Integer> getProductNameErrorLive() {
    return productNameErrorLive;
  }

  public MutableLiveData<String> getOffHelpText() {
    return offHelpText;
  }

  public MutableLiveData<String> getCreateProductTextLive() {
    return createProductTextLive;
  }

  public MutableLiveData<String> getCreatePendingProductTextLive() {
    return createPendingProductTextLive;
  }

  public MutableLiveData<Boolean> getForbidCreateProductLive() {
    return forbidCreateProductLive;
  }

  public MutableLiveData<String> getProductNameHelperTextLive() {
    return productNameHelperTextLive;
  }

  public MutableLiveData<String> getExistingProductsCategoryTextLive() {
    return existingProductsCategoryTextLive;
  }

  public boolean isPendingProductsActive() {
    return pendingProductsActive;
  }

  @NonNull
  public MutableLiveData<Boolean> getIsLoadingLive() {
    return isLoadingLive;
  }

  public boolean isFeatureEnabled(String pref) {
    if (pref == null) {
      return true;
    }
    return sharedPrefs.getBoolean(pref, true);
  }

  @Override
  protected void onCleared() {
    dlHelper.destroy();
    super.onCleared();
  }

  public static class ChooseProductViewModelFactory implements ViewModelProvider.Factory {

    private final Application application;
    private final String barcode;
    private final boolean forbidCreateProduct;
    private final boolean pendingProductsActive;

    public ChooseProductViewModelFactory(
        Application application,
        String barcode,
        boolean forbidCreateProduct,
        boolean pendingProductsActive
    ) {
      this.application = application;
      this.barcode = barcode;
      this.forbidCreateProduct = forbidCreateProduct;
      this.pendingProductsActive = pendingProductsActive;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
      return (T) new ChooseProductViewModel(
              application, barcode, forbidCreateProduct, pendingProductsActive
      );
    }
  }
}
