# Prompts

## 1.

```text
The company gave me the coding challenge FV-SEC001. What do you think about approaching this? Please read `\requirements\README.md` and summarize the requirements for me.
```

## 2.

```text
Tôi muốn chọn java
```

## 3.

```text
tạo high-level plan và đề xuất các phương pháp khả thi để giải quyết vấn đề này.
```

## 4.

```text
+ hãy sử dụng cơ chế streaming I/O và biểu diễn giá trị `spend` bằng các đơn vị số nguyên nhỏ nhất (micro-units) để tránh sai số do dấu phẩy động
+ đề xuất cấu trúc thư mục cụ thể, phương án xử lý các trường hợp ngoại lệ (sai định dạng, dữ liệu bằng không, và cách giải quyết khi có các giá trị bằng nhau).
```

## 5.

```text
Proceed with implementing the project from scratch following this structure and `CLAUDE.md`, including runtime metrics (processed/skipped rows, unique campaigns, execution time, peak memory) and unit/integration tests for edge cases and precision.
```

## 6.

```text
oke giờ tổng hợp lại các việt bạn đã làm

1. Bạn đã viết code trong 1 folder chưa? và là folder nào
2. folder đó có chứa file excel 1GB dữ liệu mẫu không?
3. project bạn dùng springboot à hay là java cơ bản
```

## 7.

```text
Có, tải và build
```

## 8.

```text
chạy thử với `ad_data.csv` và đo các thông số cho tôi
```

## 9.

```text
[screenshot] Đây là cấu trúc dự án của mình, nhưng mình đặt tên chưa chuẩn theo cấu trúc của java đúng không
```

## 10.

```text
Nhưng cấu trúc java bình thường là 3 layer controller/service/repository mà
```

## 11.

```text
@"\requirements\README.md"
/ponytail:ponytail-review Đánh giá xem dự án này đã phù hợp yêu cầu đề bài đưa ra chưa
```

## 12.

```text
Sửa các lỗi sau và thực hiện build&test:
- The BOM character is embedded directly in the source code and is invisible: replace it with "\uFEFF".
- When every data row is malformed, the app still reports success: return an error, exit with code 2, and add a test for this.
- `--help` returns an error exit code: handle it separately and exit with code 0.
```

## 13.

```text
Nhưng trong đề bài câu 1 có 1 ý, câu 2 có 2 ý nhưng trong result chỉ có 2 file csv 
```

## 14.

```text
Vậy làm sao để PO thấy được kết quả của ý 1
```

## 15.

```text
đông ý tạo thêm file output
```

## 16.

```text
README.md: bỏ phần cấu hình máy, ghi chú GC, cách kiểm chứng kết quả và số đo Docker.
```

## 17.

```text
So sánh với version tôi viết xem phiên bản nào hiệu quả hơn
"..\ad-performance-aggregator-v1"
```

## 18.

```text
nếu liệu lớn hơn (10GB), bạn sẽ đề xuất những ý tưởng và phương pháp xử lý nào?
dưới góc độ của senior, bạn sẽ giải quyết vấn đề này như thế nào để đảm bảo chi phí thấp và có một tầm nhìn kiến ​​trúc bao quát?
```

## 19.

```text
nếu chúng ta mở rộng quy mô lên 100GB, liệu tốc độ xử lý là bao nhiêu?, có nên sử dụng đa luồng để tăng tốc không? 
```

## 20.

```text
Vui lòng bổ sung một mục "Mở rộng quy mô" vào tệp README.md.
```