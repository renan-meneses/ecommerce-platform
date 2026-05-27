package com.example.ecommerce.application.port.out;

import com.example.ecommerce.domain.model.User;

public interface CurrentUserPort {
    User getCurrentUser();
    Long getCurrentUserId();
    String getCurrentAuth0UserId();
}
