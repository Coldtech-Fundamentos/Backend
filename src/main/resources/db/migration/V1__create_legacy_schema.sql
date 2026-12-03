-- Compatible with schemas previously initialized by the Compose monolith.

CREATE TABLE IF NOT EXISTS `alerts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(1000) NOT NULL,
  `equipment_id` bigint NOT NULL,
  `severity` enum('Critical','Warning') NOT NULL,
  `site_id` bigint NOT NULL,
  `status` enum('ACKNOWLEDGED','ACTIVE','CLOSED','RESOLVED') NOT NULL,
  `tenant_id` bigint NOT NULL,
  `type` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `equipment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created` datetime(6) NOT NULL,
  `equipment_id` binary(16) NOT NULL,
  `installed` datetime(6) DEFAULT NULL,
  `last_seen` datetime(6) DEFAULT NULL,
  `manufacturer` varchar(255) NOT NULL,
  `model` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `online` bit(1) NOT NULL,
  `owner_id` bigint NOT NULL,
  `serial` varchar(255) NOT NULL,
  `set_point` float DEFAULT NULL,
  `status` enum('ACTIVE','MAINTENANCE','OFF') NOT NULL,
  `type` varchar(255) NOT NULL,
  `updated` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK4fifs994jbukrs2w20a01cdqn` (`equipment_id`),
  UNIQUE KEY `UKi51icak4d74amqfrporaemk1x` (`serial`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `interventions` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `end_time` datetime(6) DEFAULT NULL,
  `service_request_id` int DEFAULT NULL,
  `start_time` datetime(6) NOT NULL,
  `status` enum('COMPLETED','PENDING') NOT NULL,
  `summary` varchar(255) DEFAULT NULL,
  `technician_id` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `reports` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `content` text,
  `equipment_id` int DEFAULT NULL,
  `status` enum('CANCELED','COMPLETED','IN_PROGRESS') DEFAULT NULL,
  `summary` varchar(255) DEFAULT NULL,
  `tenant_id` int DEFAULT NULL,
  `title` varchar(255) DEFAULT NULL,
  `type` enum('AUDIT','INCIDENT','INSPECTION','MAINTENANCE') DEFAULT NULL,
  `url` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `reviews` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `comment` varchar(255) NOT NULL,
  `rating` int DEFAULT NULL,
  `service_request_id` int DEFAULT NULL,
  `technician_id` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `service_requests` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `assigned_to` int DEFAULT NULL,
  `canceled_at` datetime(6) DEFAULT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `equipment_id` int DEFAULT NULL,
  `origin` varchar(255) DEFAULT NULL,
  `priority` enum('HIGH','LOW','MEDIUM') NOT NULL,
  `requester_id` int DEFAULT NULL,
  `site_id` int DEFAULT NULL,
  `status` enum('ACCEPTED','CANCELED','COMPLETED','IN_PROGRESS','PENDING','REJECTED') NOT NULL,
  `technician_id` int DEFAULT NULL,
  `type` enum('CORRECTIVE','PREVENTIVE') NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `sites` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `address` varchar(255) NOT NULL,
  `contact_name` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `owner_id` bigint NOT NULL,
  `phone` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `technicians` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `provider_id` int NOT NULL,
  `specialty` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `password` varchar(120) NOT NULL,
  `role` enum('Owner','Provider') DEFAULT NULL,
  `username` varchar(50) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKr43af9ap4edm43mmtq01oddj6` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `intervention_photos` (
  `intervention_id` int NOT NULL,
  `photo_url` varchar(255) DEFAULT NULL,
  KEY `FKdrny96hrmir0g2qc353debueo` (`intervention_id`),
  CONSTRAINT `FKdrny96hrmir0g2qc353debueo` FOREIGN KEY (`intervention_id`) REFERENCES `interventions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
