🌸 Praktikum 9 — Continuous Integration & Deployment
📌 TI Spring Boot — Deployment, Docker, Kubernetes, CI/CD
1. 📷 Bukti Deployment

![alt text](image.png)
![alt text](image-1.png)
![alt text](image-2.png)
![alt text](image-3.png)
![alt text](image-4.png)
![alt text](image-5.png)
![alt text](image-8.png)
![alt text](image-9.png)

2. 🌸 Pipeline CI/CD — Model Dasar
![alt text](image-6.png)

Pipeline CI/CD pertama adalah pipeline sederhana yang terdiri dari tiga tahapan inti, yaitu proses Build & Dockerize, Push to Registry, dan Deploy. Pada tahap Build & Dockerize, pipeline mengambil kode Spring Boot yang ada di repository, lalu melakukan proses build sehingga menghasilkan file JAR sekaligus membuat Docker Image berdasarkan Dockerfile. Tahap selanjutnya, Push to Registry, bertugas mengirim Docker Image yang telah berhasil dibuat ke Docker Registry seperti DockerHub sehingga image tersebut dapat ditarik oleh server deployment. Setelah itu, tahap Deploy dilakukan untuk menarik image terbaru dari registry dan menjalankannya di server target agar aplikasi dapat diakses. Pipeline model pertama ini cepat, ringan, dan cocok untuk proyek kecil atau percobaan awal, tetapi memiliki kelemahan karena tidak adanya proses testing maupun security scanning yang membuatnya kurang aman dan kurang andal untuk skala produksi.

3. 🌸 Pipeline CI/CD — Model Improvement
![alt text](image-7.png)

Pipeline kedua adalah penyempurnaan dari pipeline pertama dengan menambahkan lebih banyak proses yang meningkatkan kualitas, keamanan, dan stabilitas aplikasi. Tahap awal pipeline ini adalah Source Code Check yang melakukan linting dan static analysis untuk mendeteksi masalah sedini mungkin. Setelah itu, tahap Build & Unit Test melakukan build aplikasi sekaligus menjalankan unit test dan integration test, memastikan bahwa fungsionalitas inti bekerja sebagaimana mestinya. Selanjutnya, pada tahap Dockerize & Security Scan, Docker Image dibuat dari aplikasi yang sudah lulus tes dan kemudian dipindai menggunakan alat keamanan seperti Trivy atau Clair untuk memastikan tidak ada kerentanan pada base image. Setelah image aman, image tersebut dikirim ke registry. Pipeline ini juga menjalankan tahapan Deploy to Staging/UAT untuk memastikan aplikasi dapat diuji secara end-to-end sebelum benar-benar masuk produksi. Proses pengujian lanjutan seperti E2E Test dan Performance Test memastikan pengalaman pengguna dan performa aplikasi stabil. Tahap terakhir adalah manual approval sebagai gerbang pengamanan sebelum masuk ke produksi. Pipeline ini menerapkan prinsip “Shift Left” dan menghasilkan rilis yang lebih aman dan terkontrol.

4. 🌸 Pentingnya Elastic IP pada EC2

EC2 instance perlu dikaitkan dengan Elastic IP karena Elastic IP bersifat statis dan tidak berubah meskipun instance dihentikan atau dijalankan ulang. Hal ini sangat penting untuk aplikasi yang diakses publik seperti backend, karena alamat IP yang konsisten memastikan konfigurasi DNS tetap valid dan akses ke server tidak terganggu. Tanpa Elastic IP, EC2 hanya mendapatkan IP publik dinamis yang berubah setiap restart, sehingga aplikasi bisa tiba-tiba tidak dapat diakses dan konfigurasi jaringan menjadi rusak. Elastic IP menjaga kestabilan koneksi dan sangat penting untuk deployment production.

5. 🌸 Perbedaan Utama Docker dan Kubernetes

Docker dan Kubernetes memiliki peran berbeda meskipun keduanya bekerja saling melengkapi. Docker berfokus pada proses pembuatan, pengemasan, dan menjalankan aplikasi dalam bentuk kontainer. Dengan Docker, aplikasi menjadi portabel dan dapat dijalankan konsisten di berbagai lingkungan. Sementara itu, Kubernetes berfungsi sebagai sistem orkestrasi yang mengelola banyak kontainer secara otomatis, termasuk penjadwalan, self-healing, scaling, hingga networking antar-service. Dalam praktikum ini, Docker digunakan untuk membuat image backend, frontend, dan database, sementara Kubernetes digunakan untuk menjalankan, mengatur, dan menjaga stabilitas aplikasi melalui cluster.

6. 🌸 Proses Paling Penting pada Pipeline

Proses paling penting dalam pipeline CI/CD adalah tahap Deployment karena pada tahap ini aplikasi akhirnya tersedia untuk digunakan oleh pengguna. Namun, proses pembuatan Docker Image pada tahap CI juga sangat krusial karena menghasilkan artifact yang bersifat immutable. Image yang immutable menjamin bahwa lingkungan yang diuji sama persis dengan lingkungan production sehingga sangat menjaga konsistensi dan stabilitas aplikasi. Jika proses build dan pembuatan image salah, seluruh pipeline dapat gagal sehingga tahap ini menjadi landasan keberhasilan deployment.

7. 🌸 Fungsi Kelima File Konfigurasi Kubernetes

Konfigurasi Kubernetes terdiri dari lima file yang memiliki fungsi masing-masing. File Deployment digunakan untuk mendefinisikan Pod, ReplicaSet, dan jumlah replika yang dijalankan. File Service berfungsi memberikan akses jaringan internal yang stabil sehingga Pod tetap dapat diakses meskipun terjadi restart. File Ingress mengatur bagaimana permintaan eksternal (HTTP/HTTPS) diarahkan ke service internal. Selain itu, terdapat secret.yaml yang menyimpan data sensitif seperti password dalam bentuk terenkripsi dan config.yaml yang memuat variabel lingkungan non-sensitif seperti URL service atau konfigurasi tertentu yang bisa berbeda antar-environment. Kelima file ini bekerja bersama untuk menjaga konfigurasi Kubernetes tetap aman, terstruktur, dan fleksibel.

8. 🌸 Start on Restart pada Docker dan Kubernetes

Konfigurasi start on restart diterapkan baik pada Docker maupun Kubernetes. Pada Docker, hal ini dikonfigurasi melalui docker-compose dengan menambahkan restart: unless-stopped sehingga kontainer secara otomatis berjalan kembali setelah server melakukan reboot. Pada Kubernetes, fitur restart diatur menggunakan restartPolicy dengan nilai default Always sehingga Pod akan otomatis dijalankan ulang jika kontainer mati. Mekanisme ini membuat sistem lebih tahan terhadap kegagalan dan memastikan layanan tetap berjalan tanpa perlu restart manual.

9. 🌸 Keuntungan Menggunakan Kubernetes untuk Deployment

Menggunakan Kubernetes memberikan banyak keuntungan dibandingkan menjalankan Docker image secara langsung di server. Kubernetes memiliki kemampuan self-healing yang secara otomatis mengganti Pod yang gagal. Selain itu, Kubernetes menyediakan mekanisme scaling otomatis, load balancing internal, rollout dan rollback deployment yang aman, serta persistent storage yang membuat Pod baru tetap terhubung ke data lama. Kubernetes juga mendukung service discovery dan pengelolaan trafik secara terstruktur sehingga membuat sistem lebih stabil dan siap untuk skala produksi.

10. 🌸 Perbedaan ClusterIP, NodePort, dan LoadBalancer

ClusterIP adalah tipe service yang hanya memungkinkan akses dari dalam cluster dan merupakan pilihan paling aman serta ideal untuk backend atau service internal. NodePort membuka akses dari luar cluster melalui port tertentu pada setiap node sehingga cocok untuk pengujian sederhana tetapi kurang aman untuk production. LoadBalancer merupakan fitur cloud yang menyediakan IP publik sekaligus load balancing otomatis yang cocok untuk aplikasi besar di cloud. Pada praktikum ini, ClusterIP dipilih karena semua akses publik dilakukan melalui Ingress, bukan langsung ke service.

11. 🌸 Pelajaran Terpenting dari Proses CI/CD

Pelajaran terpenting yang didapat dari proses deployment otomatis adalah pentingnya konsep immutability dan otomatisasi. Dengan CI/CD, setiap perubahan kode diuji secara otomatis melalui unit test, integration test, hingga build Docker image sehingga meminimalkan risiko kesalahan manual. Deployment juga menjadi lebih cepat dan stabil karena prosesnya konsisten dan terukur. Konsep CI/CD dapat diterapkan pada proyek lain dengan mengaktifkan otomatisasi pada tahap build, testing, serta deployment menuju environment seperti staging atau production, baik menggunakan server tradisional maupun Kubernetes.
