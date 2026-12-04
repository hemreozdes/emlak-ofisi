package com.hemreozdes.emlak_ofisi.common.error;

import java.util.Objects;

/**
 * İş kuralı ihlallerini taşıyan tek istisna türü (onaylanan tasarım: seçenek A).
 * HTTP durumu istisnanın türünden değil, taşıdığı ErrorCode'dan gelir; bu yüzden
 * "404 istisnası + 409 kodu" gibi tutarsız bir eşleşme kurulamaz.
 *
 * RuntimeException'dan türer: Spring'in @Transactional'ı varsayılan olarak yalnızca
 * unchecked istisnalarda geri alma (rollback) yapar. İş kuralı ihlal edilirse yarım
 * kalan veritabanı değişiklikleri otomatik geri alınır.
 *
 * final: Alt sınıf açılmasını engeller. Böylece reddedilen "tür başına alt sınıf"
 * yapısı (seçenek B) zamanla sessizce geri gelemez.
 */
public final class DomainException extends RuntimeException {

    private final ErrorCode errorCode; // istemciye gidecek code ve HTTP durumunun tek kaynağı

    /**
     * @param errorCode hata kodu; durum ve "code" alanı buradan okunur
     * @param detail    istemciye gidecek Türkçe açıklama. Kişisel veri (ad, telefon vb.) İÇERMEZ;
     *                  kayıt kimliği (id) gibi teknik bilgiler kabul edilir.
     */
    public DomainException(ErrorCode errorCode, String detail) {
        super(detail); // detail, Throwable'ın mesajı olur → loglarda da görünür
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode boş olamaz");
        if (detail == null || detail.isBlank()) {
            // Açıklamasız hata istemciye anlamsız bir yanıt üretir; geliştirme anında yakalanmalı
            throw new IllegalArgumentException("detail boş olamaz");
        }
    }

    /** Hata kodu: handler HTTP durumunu ve "code" alanını buradan alır. */
    public ErrorCode errorCode() {
        return errorCode;
    }

    /** İstemciye gidecek açıklama (Throwable mesajıyla aynı). */
    public String detail() {
        return getMessage();
    }
}