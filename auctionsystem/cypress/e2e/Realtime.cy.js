describe('Integration - Kiểm thử Real-time (WebSockets) toàn hệ thống', () => {
    
    let userToken = '';
    let sellerToken = '';
  
    before(() => {
      // Lấy Token của Khách hàng (User B - Người đặt giá ngầm)
      cy.request('POST', '/api/auth/login', { email: 'user@gmail.com', password: '12345678' }).then((res) => {
        userToken = res.body.token;
      });
      // Lấy Token của Seller (User A - Người mở UI xem trực tiếp)
      cy.request('POST', '/api/auth/login', { email: 'phobo0hanh@gmail.com', password: 'Whisky2004' }).then((res) => {
        sellerToken = res.body.token;
      });
    });
  
    beforeEach(() => {
      cy.clearLocalStorage();
    });
  
    it('TC01: [Trang Chủ] Tự động nhảy giá khi có người khác đặt thầu (Bidding WebSocket)', () => {
      // Bước 1: Giả lập 1 khách hàng vãng lai đang mở trang chủ (Chưa đăng nhập)
      cy.visit('/');
      cy.wait(1000); // Đợi WebSocket Connect xong
  
      // Lấy giá hiện tại của phiên đấu giá đầu tiên trên màn hình
      cy.get('.auction-item').first().as('firstAuction');
      cy.get('@firstAuction').invoke('attr', 'data-id').then((auctionId) => {
        
        cy.get('@firstAuction').find('.item-price').invoke('text').then((priceText) => {
          // Bước 2: User B (đã có userToken) âm thầm gọi API đặt một mức giá cực lớn
          const currentPrice = parseInt(priceText.replace(/[^0-9]/g, ''));
          const massiveBid = currentPrice + 500000;
  
          cy.log(`User B âm thầm đặt giá: ${massiveBid} cho Auction ID: ${auctionId}`);
          cy.request({
            method: 'POST',
            url: '/api/bids',
            headers: { 'Authorization': `Bearer ${userToken}` },
            body: { auctionId: parseInt(auctionId), amount: massiveBid },
            failOnStatusCode: false
          }).then(() => {
            
            // Bước 3: Kiểm tra xem màn hình của Khách vãng lai có TỰ ĐỘNG thay đổi giá không (KHÔNG F5)
            cy.log('Kiểm tra DOM tự động update qua WebSocket');
            // Số 500.000 (Ví dụ) phải tự xuất hiện trên UI
            cy.get('@firstAuction').find('.item-price').should('not.have.text', priceText);
            cy.get('@firstAuction').find('.item-bidder').should('not.contain', 'Chưa có');
          });
        });
      });
    });
  
    it('TC02: [Seller] Tự động cập nhật số dư ví khi Admin duyệt Rút tiền (Wallet WebSocket)', () => {
      // Bước 1: Đăng nhập giao diện Seller
      window.localStorage.setItem('token', sellerToken);
      cy.visit('/seller.html');
      cy.get('a[onclick="showSection(\'dashboard\')"]').click();
      cy.wait(1000); // Chờ WebSocket
  
      cy.get('#walletBalance').invoke('text').then((oldBalance) => {
        
        // Bước 2: Giả lập Admin gọi API duyệt rút tiền hoặc hệ thống MoMo IPN gọi nạp tiền
        // Ở đây ta gọi IPN Nạp tiền để giả lập tiền vào ví của Seller
        cy.log('Hệ thống MoMo tự động báo nạp tiền thành công');
        cy.request({
          method: 'POST',
          url: '/api/payments/momo-ipn',
          body: { orderId: "DUMMY_IPN_ORDER", amount: 150000, resultCode: 0, signature: "Bypass_For_Test" }, // Chú ý: Cần bypass security hoặc lấy đúng order thật
          failOnStatusCode: false
        });
  
        // Bước 3: Xem Toast thông báo nhảy lên và số dư thay đổi
        cy.get('.toastify').should('contain', 'thành công');
        cy.get('#walletBalance').should('not.have.text', oldBalance);
      });
    });
  });