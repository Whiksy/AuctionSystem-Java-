describe('Kiểm thử Logic API, RBAC, Chịu tải & Bảo mật', () => {
  
  // Số lượng request bắn liên tục để test tải Server 8GB RAM
  const ITERATIONS = 20; // Giảm xuống 20 để tập trung test chức năng RBAC
  
  const accounts = {
    admin: { email: 'xiaogin2004@gmail.com', password: 'Whisky2004' },
    seller: { email: 'phobo0hanh@gmail.com', password: 'Whisky2004' },
    user: { email: 'user@gmail.com', password: '12345678' }
  };

  // =====================================================================
  // NHÓM 1: KIỂM THỬ LOGIC & RBAC (Chạy trước để không bị dính thẻ đỏ IP)
  // =====================================================================

  it('[Bảo mật] Kiểm tra chống SQL Injection trên API Tìm kiếm', () => {
    // Gửi chuỗi tấn công SQL Injection cơ bản
    const sqlInjectionPayload = "1' OR '1'='1'; DROP TABLE users;--";
    cy.request({
      method: 'GET',
      url: `/api/auctions/search?q=${encodeURIComponent(sqlInjectionPayload)}`,
      failOnStatusCode: false
    }).then((response) => {
      // Server Spring Data JPA (Hibernate) xử lý an toàn nên sẽ trả về 200 với mảng rỗng,
      // hoặc 400 Bad Request, TUYỆT ĐỐI không được sập server (500)
      expect(response.status).to.be.oneOf([200, 400]);
    });
  });

  it('[Bảo mật] Chặn truy cập API khi thiếu JWT Token (401 Unauthorized)', () => {
    cy.request({
      method: 'GET',
      url: '/api/auth/me',
      failOnStatusCode: false
    }).then((response) => {
      // Cấu hình Spring Security phải chặn và trả về 401
      expect(response.status).to.eq(401);
    });
  });

  it('[Bảo mật] Chặn truy cập API khi dùng JWT Token giả mạo/hết hạn', () => {
    cy.request({
      method: 'GET',
      url: '/api/auth/me',
      headers: { 'Authorization': 'Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.fake_payload.fake_signature' },
      failOnStatusCode: false
    }).then((response) => {
      expect(response.status).to.eq(401);
    });
  });

  it('[RBAC Logic] Tài khoản USER không được phép gọi API của ADMIN (Báo 403 Forbidden)', () => {
    // Bước 1: Login lấy token của User
    cy.request('POST', '/api/auth/login', accounts.user).then((res) => {
      const userToken = res.body.token;
      
      // Bước 2: Cố tình dùng Token User gọi lấy Thống kê Admin
      cy.request({
        method: 'GET',
        url: '/api/admin/stats',
        headers: { 'Authorization': `Bearer ${userToken}` },
        failOnStatusCode: false
      }).then((adminRes) => {
        // Spring Security phải chặn bằng mã 403 (Forbidden), tuyệt đối không phải 200 hay 500
        expect(adminRes.status).to.eq(403);
      });
    });
  });

  it('[API Logic] Kiểm tra tính trọn vẹn của Dữ liệu Admin trả về (Pagination, Cấu trúc JSON)', () => {
    cy.request('POST', '/api/auth/login', accounts.admin).then((res) => {
      const adminToken = res.body.token;
      
      cy.request({
        method: 'GET',
        url: '/api/admin/users?page=0&limit=5',
        headers: { 'Authorization': `Bearer ${adminToken}` }
      }).then((listRes) => {
        expect(listRes.status).to.eq(200);
        // Kiểm tra xem backend (Spring Data JPA) có trả về đúng chuẩn Page object không
        expect(listRes.body).to.have.property('content');
        expect(listRes.body.content).to.be.an('array');
      });
    });
  });

  it('[Logic API] Báo lỗi (409 Conflict) khi Đăng ký trùng Email đã có trong hệ thống', () => {
    // Tạo một email ngẫu nhiên để đảm bảo lần chạy nào cũng là một email mới tinh
    const duplicateEmail = `test_dup_${Date.now()}@thaidev.net`;
    const payload = {
      email: duplicateEmail,
      password: 'password123',
      fullName: 'Test Duplicate'
    };

    // Bước 1: Đăng ký lần đầu (Kì vọng thành công 200 hoặc 201)
    cy.request({
      method: 'POST',
      url: '/api/auth/register',
      body: payload,
      failOnStatusCode: false
    }).then((response1) => {
      expect(response1.status).to.be.oneOf([200, 201]);

      // Bước 2: Cố tình đăng ký lại bằng chính email vừa rồi
      cy.request({
        method: 'POST',
        url: '/api/auth/register',
        body: payload,
        failOnStatusCode: false
      }).then((response2) => {
        // Lần 2 này AuthService bắt buộc phải phát hiện trùng lặp và ném 409 Conflict hoặc 400
        expect(response2.status).to.be.oneOf([409, 400]); 
      });
    });
  });

  it('[API Logic] Đảm bảo Seller có thể tạo Sản Phẩm đúng cấu trúc JSON (DTO)', () => {
    // Bước 1: Login lấy token Seller
    cy.request('POST', '/api/auth/login', accounts.seller).then((res) => {
      const sellerToken = res.body.token;
      
      // Bước 2: Tạo sản phẩm ảo
      cy.request({
        method: 'POST',
        url: '/api/products',
        headers: { 'Authorization': `Bearer ${sellerToken}` },
        body: {
          name: "Sản phẩm Test Cypress",
          description: "Mô tả tự động",
          priceStarting: 50000,
          stock: 10,
          condition: "NEW",
          categoryId: null,
          images: []
        },
        failOnStatusCode: false
      }).then((prodRes) => {
        // Kì vọng backend chấp nhận DTO và lưu thành công
        expect(prodRes.status).to.be.oneOf([200, 201]);
      });
    });
  });

  it('[Tích hợp] Kiểm tra API Callback của MoMo (Xác thực chữ ký HMAC)', () => {
    // Giả lập một request từ MoMo Server bắn về hệ thống
    cy.request({
      method: 'POST',
      url: '/api/payments/momo-ipn',
      body: {
        partnerCode: "MOMO_TEST",
        orderId: "ORDER_123",
        requestId: "REQ_123",
        amount: 50000,
        orderInfo: "Nap tien",
        orderType: "momo_wallet",
        transId: "TRANS_123",
        resultCode: 0,
        message: "Success",
        payType: "qr",
        responseTime: Date.now(),
        extraData: "",
        signature: "chu_ky_gia_mao_de_test_bao_mat" // Chữ ký sai
      },
      failOnStatusCode: false
    }).then((res) => {
      // Vì chữ ký sai, hệ thống backend phải từ chối (400 Bad Request)
      expect(res.status).to.eq(400);
    });
  });

  // =====================================================================
  // NHÓM 2: KIỂM THỬ TẤN CÔNG & CHỊU TẢI (Chạy cuối cùng vì dễ bị Block IP)
  // =====================================================================

  it(`Thực hiện ${ITERATIONS} request GET lấy danh sách đấu giá cùng lúc`, () => {
    for (let i = 0; i < ITERATIONS; i++) {
      cy.request({
        method: 'GET',
        url: '/api/auctions/search?page=0&limit=9&status=ACTIVE',
        failOnStatusCode: false
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.duration).to.be.lessThan(8000); 
      });
    }
  });

  it(`Thực hiện ${ITERATIONS} request POST Đăng nhập sai (Giả lập Brute-force Attack)`, () => {
    for (let i = 0; i < ITERATIONS; i++) {
      cy.request({
        method: 'POST',
        url: '/api/auth/login',
        body: {
          email: `hacker_${i}@thaidev.net`,
          password: 'password_hack_123'
        },
        failOnStatusCode: false
      }).then((response) => {
        // Thành công chặn Hacker có thể là 401 (Sai pass) hoặc 429 (Khóa IP tạm thời do spam)
        expect(response.status).to.be.oneOf([401, 429]);
      });
    }
  });

  it('[Chống DDoS RAM] Chặn Request có Payload quá lớn (>10MB)', () => {
    // Tạo một chuỗi rác dài hơn 10MB để giả lập tấn công tràn bộ nhớ (Buffer Overflow / DDoS)
    // Giảm xuống 10.1MB (Vừa đủ vượt qua giới hạn Jackson Limit 10MB của Spring Boot)
    // để tránh việc tốc độ mạng Upload quá chậm gây ra lỗi Timeout 30s của Cypress.
    const hugeString = 'A'.repeat(10.1 * 1024 * 1024); 
    
    cy.request({
      method: 'POST',
      url: '/api/auth/register',
      body: {
        email: 'hacker@thaidev.net',
        password: 'password123',
        fullName: 'Hacker Payload',
        avatar: hugeString
      },
      failOnStatusCode: false,
      timeout: 60000 // Tăng thời gian chờ mạng lên 60s đề phòng mạng Upload chậm
    }).then((response) => {
      // Nhờ cấu hình maxStringLength(10_000_000) của Jackson, request này phải bị từ chối
      // Server có thể ném 400 Bad Request, 413 Payload Too Large hoặc 500 parse error,
      expect(response.status).to.not.eq(200); 
    });
  });
});