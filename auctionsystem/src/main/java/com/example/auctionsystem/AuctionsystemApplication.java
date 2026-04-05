package com.example.auctionsystem;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.boot.web.server.Compression;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.server.ConfigurableServletWebServerFactory;
import org.springframework.util.unit.DataSize;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.core.StreamReadConstraints;
import org.springframework.boot.CommandLineRunner;

import java.net.InetAddress;
import java.net.UnknownHostException;

@EnableAsync
@SpringBootApplication
public class AuctionsystemApplication {

	private static final Logger log = LoggerFactory.getLogger(AuctionsystemApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(AuctionsystemApplication.class, args);
	}

	@Bean
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}

	/**
	 * Tùy chỉnh Jackson ObjectMapper để tăng giới hạn kích thước chuỗi JSON mà không ghi đè Bean hiện có.
	 */
	@Bean
	public Jackson2ObjectMapperBuilderCustomizer customStreamReadConstraints() {
		return builder -> builder.postConfigurer(objectMapper ->
				objectMapper.getFactory().setStreamReadConstraints(
						StreamReadConstraints.builder().maxStringLength(10_000_000).build() // Giới hạn 10MB chống DDoS RAM
				)
		);
	}

	/**
	 * Bật nén GZIP để tăng tốc độ tải trang và gửi/nhận dữ liệu gấp 30 lần.
	 */
	@Bean
	public WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> webServerFactoryCustomizer() {
		return factory -> {
			Compression compression = new Compression();
			compression.setEnabled(true);
			compression.setMimeTypes(new String[]{"text/html", "text/xml", "text/plain", "text/css", "text/javascript", "application/javascript", "application/json"});
			compression.setMinResponseSize(DataSize.ofKilobytes(1));
			factory.setCompression(compression);
		};
	}

	/**
	 * Khởi tạo dữ liệu tài khoản mẫu (Admin & Seller) tự động khi ứng dụng chạy
	
	@Bean
	public CommandLineRunner initData(
			com.example.auctionsystem.repository.UserRepository userRepository,
			com.example.auctionsystem.repository.RoleRepository roleRepository,
			com.example.auctionsystem.repository.WalletRepository walletRepository,
			org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
		return args -> {
			com.example.auctionsystem.entity.Role adminRole = roleRepository.findByName("ADMIN").orElse(null);
			com.example.auctionsystem.entity.Role sellerRole = roleRepository.findByName("SELLER").orElse(null);

			// 1. Tạo tài khoản ADMIN
			if (adminRole != null && !userRepository.existsByEmail("xiaogin2004@gmail.com")) {
				com.example.auctionsystem.entity.User admin = com.example.auctionsystem.entity.User.builder()
						.email("xiaogin2004@gmail.com")
						.passwordHash(passwordEncoder.encode("Whisky2004"))
						.fullName("Xiaogin (Admin)")
						.phone("0328247905")
						.address("HCM")
						.isActive(true)
						.isVerified(true) // Xác thực luôn không cần check OTP
						.build();
				admin.addRole(adminRole);
				com.example.auctionsystem.entity.User savedAdmin = userRepository.save(admin);
				try {
					walletRepository.save(com.example.auctionsystem.entity.Wallet.builder().user(savedAdmin).build());
				} catch (Exception e) {
					log.warn(">> Khởi tạo Ví cho ADMIN bị bỏ qua do đã tồn tại.");
				}
				log.info(">> Đã khởi tạo thành công tài khoản ADMIN: xiaogin2004@gmail.com");
			}

			// 2. Tạo tài khoản SELLER
			if (sellerRole != null && !userRepository.existsByEmail("phobo0hanh@gmail.com")) {
				com.example.auctionsystem.entity.User seller = com.example.auctionsystem.entity.User.builder()
						.email("phobo0hanh@gmail.com")
						.passwordHash(passwordEncoder.encode("Whisky2004"))
						.fullName("Phobo (Seller)")
						.phone("0345001025")
						.address("HCM")
						.isActive(true)
						.isVerified(true) // Xác thực luôn không cần check OTP
						.build();
				seller.addRole(sellerRole);
				com.example.auctionsystem.entity.User savedSeller = userRepository.save(seller);
				try {
					walletRepository.save(com.example.auctionsystem.entity.Wallet.builder().user(savedSeller).build());
				} catch (Exception e) {
					log.warn(">> Khởi tạo Ví cho SELLER bị bỏ qua do đã tồn tại.");
				}
				log.info(">> Đã khởi tạo thành công tài khoản SELLER: phobo0hanh@gmail.com");
			}
		};
	}*/

	@EventListener(ApplicationReadyEvent.class)
	public void logStartupInfo(ApplicationReadyEvent event) {
		Environment env = event.getApplicationContext().getEnvironment();
		String protocol = "http";
		if (env.getProperty("server.ssl.key-store") != null) {
			protocol = "https";
		}
		String serverPort = env.getProperty("server.port", "8080");
		String contextPath = env.getProperty("server.servlet.context-path", "/");
		if (contextPath.equals("/")) {
			contextPath = "";
		}
		String hostAddress = "localhost";
		try {
			hostAddress = InetAddress.getLocalHost().getHostAddress();
		} catch (UnknownHostException e) {
			log.warn("Lỗi không thể xác định IP nội bộ", e);
		}

		String appName = env.getProperty("app.name", "AuctionSystem");
		String[] activeProfiles = env.getActiveProfiles();
		String profiles = activeProfiles.length == 0 ? String.join(",", env.getDefaultProfiles()) : String.join(",", activeProfiles);

		log.info("""

			-----------------------------------------------------------------------------------
				Ung dung '{}' dang chay!
				- Truy cap cuc bo (Local): \t{}://localhost:{}{}
				- Truy cap mang (IP): \t\t{}://{}:{}{}
				- Truy cap cong cong (Public):\thttps://thaidev.net
				- Ho so kich hoat (Profile): \t{}
			-----------------------------------------------------------------------------------""",
				 appName,
				 protocol, serverPort, contextPath,
				 protocol, hostAddress, serverPort, contextPath,
				 profiles);
	}
}
