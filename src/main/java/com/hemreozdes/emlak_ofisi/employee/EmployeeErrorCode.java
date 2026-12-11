package com.hemreozdes.emlak_ofisi.employee;

import com.hemreozdes.emlak_ofisi.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * employee modülünün hata kodları (modül önekli: EMPLOYEE_*). Paket-özel: yalnızca bu modül fırlatır;
 * istemci yalnızca "code" alanındaki metni görür.
 */
enum EmployeeErrorCode implements ErrorCode {

    EMPLOYEE_NOT_FOUND(HttpStatus.NOT_FOUND),
    EMPLOYEE_EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT);

    private final HttpStatus status;

    EmployeeErrorCode(HttpStatus status) {
        this.status = status;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public HttpStatus status() {
        return status;
    }
}