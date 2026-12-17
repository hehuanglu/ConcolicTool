# Kiểm tra hướng dẫn chạy trên máy hiện tại

Đã chạy nguyên khối quick start lấy từ README bằng zsh, starting cwd là `finaltool/` để kiểm tra trường hợp người dùng mở project con trong VS Code. Không giả định biến CACHE/NATIVE từ lượt trước. Maven offline build và main exit 0; kết quả 4 input compile/replay/branchTrace PASS, 4/4 CFG edge goals WITNESSED. Oracle vẫn PARTIAL và fullM2 INCOMPLETE; đây là smoke kiểm tra thao tác chạy, không phải full acceptance rerun.

- [Script nguyên văn từ README](README-quickstart.sh)
- [Receipt](receipt.json), [stdout](stdout.txt), [stderr](stderr.txt)
- [Kiểm tra kết quả](result-check.json)

Output thực tế: `/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/manual-demo.9nlfKM/result`.

README đã có cd tuyệt đối, khối lệnh tự đầy đủ, output riêng từng run, hướng dẫn thay PROJECT/SOURCE/METHOD và mở kết quả. Nút Java IDE Run/Debug không được kiểm tra trong lượt này; đường chạy được xác nhận là Terminal CLI. Không chỉnh engine, expected behavior hoặc raw evidence cũ; không chạy JUnit lại.
