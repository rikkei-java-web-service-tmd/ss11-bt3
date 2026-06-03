# Phan 1 - Phan tich logic

## Kich ban phuc tap

Nguoi dung A them san pham X vao gio hang voi so luong 5 khi ton kho hien tai cua X la 10. Gio hang cua A luu mot `CartItem` co `productId = X`, `quantity = 5` va gia hien hanh tai thoi diem thao tac.

Ngay sau do, nguoi dung B dat mua thanh cong 6 san pham X. Ton kho thuc te cua X giam tu 10 xuong 4. Luc nay gio hang cua A van dang hien thi 5 san pham X, nhung du lieu trong gio khong con phu hop voi ton kho hien tai.

Tiep theo, nguoi dung A cap nhat so luong san pham X trong gio hang len 7. `ShoppingCartService` phai doc lai `Product` hien hanh tu `ProductRepository`, khong duoc chi tin vao du lieu cu trong `ShoppingCart`. Vi ton kho moi chi con 4, thao tac cap nhat len 7 phai bi tu choi bang loi ro rang nhu `Insufficient stock for product: X`, va `CartRepository.save()` khong duoc goi.

## Diem co the gay loi

1. Kiem tra ton kho bang du lieu cu: Neu service chi dua vao so luong ton kho da doc truoc do, gio hang co the cho phep A cap nhat len 7 du trong kho chi con 4.
2. Khong validate so luong duong: Neu quantity bang 0 hoac am, tong tien co the sai, dong gio hang tro nen vo nghia, hoac co the bi loi khi thanh toan.
3. Gia khong duoc lam moi: Neu san pham X doi gia sau khi duoc them vao gio, tong tien phai tinh theo gia hien hanh. Neu service giu gia cu, nguoi dung co the thanh toan sai so tien.
4. San pham da bi xoa: Neu X khong con ton tai trong bang product nhung van nam trong gio, thao tac update phai bao loi ro rang vi khong con product hien hanh de kiem tra gia va ton kho. Rieng thao tac remove nen cho phep xoa item cu theo `productId` de nguoi dung don sach gio hang.
5. Khong kiem soat luong save: Neu service van goi `save()` sau khi validation that bai, gio hang co the bi luu o trang thai sai.
6. Tuong tac dong thoi: Hai nguoi dung cung cap nhat mot san pham gan nhu cung luc co the tao race condition. Unit test co the mo phong ton kho da giam bang `when(productRepository.findById()).thenReturn(productMoi)`, con o muc integration/production can them transaction, locking hoac kiem tra ton kho lai tai buoc dat hang.

## Ngoai le va hanh vi khong mong muon neu khong kiem thu ky

- `IllegalArgumentException` khong ro thong diep, lam UI khong biet hien thi loi gi.
- `NoSuchElementException` hoac `NullPointerException` khi product/cart/item khong ton tai.
- Gio hang luu quantity vuot ton kho, gay that bai o buoc checkout.
- Tong tien sai do su dung gia cu thay vi gia hien hanh.
- Nguoi dung khong xoa duoc san pham da ngung kinh doanh ra khoi gio hang.
- Repository bi goi sai thu tu hoac luu du lieu sau khi validation that bai, lam du lieu gio hang khong nhat quan.
