package com.pricepulse.services;

import com.pricepulse.exceptions.ApiRequestException;
import com.pricepulse.exceptions.JsonDataException;
import com.pricepulse.models.Product;

import java.util.List;

public interface ApiService {
    List<Product> searchProducts(String query)
            throws ApiRequestException, JsonDataException;
}
