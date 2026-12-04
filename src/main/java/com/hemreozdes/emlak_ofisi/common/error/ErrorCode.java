package com.hemreozdes.emlak_ofisi.common.error;

import org.springframework.http.HttpStatus;

/**
 * İstemcinin makine olarak okuyacağı hata kodu sözleşmesi.
 * Her modül kendi hata kodlarını bu arayüzü uygulayan bir enum ile tanımlar (ör. CustomerErrorCode).
 *
 * Tasarım gerekçesi (GRASP - Information Expert): Bir hatanın hangi HTTP durumuyla döneceğini
 * en iyi hata kodunun kendisi bilir. Böylece "404 istisnası + 409 kodu" gibi tutarsız bir
 * eşleşme tasarım seviyesinde imkânsız olur.
 * Protected Variations: Yeni modüller yeni kodlar ekler; hata yakalayıcı (handler) değişmez.
 */
public interface ErrorCode {

    /** İstemciye "code" alanında giden sabit metin; ör. "CUSTOMER_NOT_FOUND". Sonradan değiştirilmez (API sözleşmesi). */
    String code();

    /** Bu hata kodunun döneceği HTTP durumu. */
    HttpStatus status();
}