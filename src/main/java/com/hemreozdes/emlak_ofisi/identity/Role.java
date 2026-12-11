package com.hemreozdes.emlak_ofisi.identity;

/**
 * Hesap rolü. Spring Security'de "ROLE_" önekiyle yetkiye dönüşür (ROLE_ADMIN, ROLE_EMPLOYEE; S1-4).
 * Veritabanında ad olarak saklanır (EnumType.STRING): sıra numarası saklansaydı enum'a araya değer eklemek
 * mevcut kayıtların anlamını bozardı.
 */
enum Role {
    ADMIN,     // tüm okuma ve yazma
    EMPLOYEE   // salt okunur, yalnızca kendi aksiyon/kararları
}