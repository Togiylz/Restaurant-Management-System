package com.restaurantmanagement; // Paket adınız

public abstract class Staff {
    protected int id;
    protected String name;
    protected String phone;
    protected String password; // Şifreleme olmasa da modelde tutuluyor

    public Staff(int id, String name, String phone, String password) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.password = password;
    }

    // --- Mevcut Getter'lar ---
    public int getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getPassword() { return password; }
    public abstract String getRole(); // Alt sınıflar implemente edecek

    // --- YENİ EKLENEN SETTER METOTLARI ---
    public void setName(String name) {
        // İsteğe bağlı: Basit null/boş kontrolü eklenebilir
        if (name != null && !name.trim().isEmpty()) {
            this.name = name.trim();
        }
    }

    public void setPhone(String phone) {
        // İsteğe bağlı: Basit null/boş kontrolü veya format kontrolü eklenebilir
         if (phone != null && !phone.trim().isEmpty()) {
            this.phone = phone.trim();
         }
    }

    /**
     * Bu metot genellikle doğrudan kullanılmaz. Şifre güncelleme işlemi
     * güvenlik nedeniyle genellikle StaffDAO.updateStaffPassword üzerinden yapılır.
     * Ancak, nesneyi güncel tutmak için eklenebilir.
     * @param password Yeni şifre (düz metin)
     */
    public void setPassword(String password) {
        this.password = password;
    }
    // ---------------------------------------
}