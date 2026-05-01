
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `attendance` (
                              `attendance_date` date NOT NULL,
                              `deleted` tinyint(1) DEFAULT NULL,
                              `attendance_id` bigint NOT NULL AUTO_INCREMENT,
                              `created_at` datetime(6) DEFAULT NULL,
                              `updated_at` datetime(6) DEFAULT NULL,
                              `user_id` bigint NOT NULL,
                              PRIMARY KEY (`attendance_id`),
                              UNIQUE KEY `uk_user_date` (`user_id`,`attendance_date`),
                              CONSTRAINT `FKjcaqd29v2qy723owsdah2t8vx` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `character_data` (
                                  `exp` int NOT NULL,
                                  `level` int NOT NULL AUTO_INCREMENT,
                                  `character_image_url` varchar(500) NOT NULL,
                                  `character_level` varchar(255) NOT NULL,
                                  `character_name` varchar(255) NOT NULL,
                                  `level_description` text,
                                  PRIMARY KEY (`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `content` (
                           `deleted` tinyint(1) DEFAULT NULL,
                           `hits` int NOT NULL DEFAULT '0',
                           `batch_time` datetime(6) NOT NULL,
                           `content_date` datetime(6) NOT NULL,
                           `content_id` bigint NOT NULL AUTO_INCREMENT,
                           `created_at` datetime(6) DEFAULT NULL,
                           `news_article_id` bigint DEFAULT NULL,
                           `updated_at` datetime(6) DEFAULT NULL,
                           `title` varchar(100) NOT NULL,
                           `image_url` varchar(500) DEFAULT NULL,
                           `content_body` longtext NOT NULL,
                           `content_category` enum('ECONOMY','IT_SCIENCE','LIFE_CULTURE','POLITICS','SOCIETY','WORLD') NOT NULL,
                           `content_level` enum('ADVANCED','BEGINNER','INTERMEDIATE') NOT NULL,
                           `source` varchar(100) DEFAULT NULL,
                           PRIMARY KEY (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `content_difficulty_evaluation` (
                                                 `deleted` tinyint(1) DEFAULT NULL,
                                                 `content_difficulty_evaluation_id` bigint NOT NULL AUTO_INCREMENT,
                                                 `created_at` datetime(6) DEFAULT NULL,
                                                 `read_content_id` bigint NOT NULL,
                                                 `updated_at` datetime(6) DEFAULT NULL,
                                                 `content_difficulty` enum('EASY','HARD','MEDIUM') NOT NULL,
                                                 PRIMARY KEY (`content_difficulty_evaluation_id`),
                                                 UNIQUE KEY `UKimjcihktsrbyq8by9wkqsii8u` (`read_content_id`),
                                                 CONSTRAINT `FK3v8oefpyl9y14ck6g4x5h0si5` FOREIGN KEY (`read_content_id`) REFERENCES `read_content` (`read_content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `difficulty_basetime` (
                                       `base_time` datetime(6) NOT NULL,
                                       `base_time_id` bigint NOT NULL AUTO_INCREMENT,
                                       `content_id` bigint NOT NULL,
                                       `user_id` bigint NOT NULL,
                                       PRIMARY KEY (`base_time_id`),
                                       UNIQUE KEY `UKk43r7c371vygxqa6l32frdo0` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fcm_token` (
                             `token_id` bigint NOT NULL AUTO_INCREMENT,
                             `created_at` datetime(6) DEFAULT NULL,
                             `platform_type` tinyint DEFAULT NULL,
                             `token` varchar(255) DEFAULT NULL,
                             `updated_at` datetime(6) DEFAULT NULL,
                             `user_id` bigint DEFAULT NULL,
                             `active` bit(1) DEFAULT NULL,
                             `last_logout_at` datetime(6) DEFAULT NULL,
                             `last_registered_at` datetime(6) DEFAULT NULL,
                             PRIMARY KEY (`token_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inquiry` (
                           `inquiry_id` bigint NOT NULL AUTO_INCREMENT,
                           `content` text,
                           `created_at` datetime(6) DEFAULT NULL,
                           `reply_email` varchar(255) DEFAULT NULL,
                           `user_id` bigint DEFAULT NULL,
                           PRIMARY KEY (`inquiry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `level_definitions` (
                                     `id` bigint NOT NULL AUTO_INCREMENT,
                                     `time_guide` varchar(500) NOT NULL,
                                     `description` text NOT NULL,
                                     `level` enum('ADVANCED','BEGINNER','INTERMEDIATE') NOT NULL,
                                     PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `mission` (
                           `current_progress` int NOT NULL,
                           `deleted` tinyint(1) DEFAULT NULL,
                           `is_completd` tinyint(1) NOT NULL,
                           `is_locked_mission_type` tinyint(1) NOT NULL,
                           `target_goal` int NOT NULL,
                           `created_at` datetime(6) DEFAULT NULL,
                           `id` bigint NOT NULL AUTO_INCREMENT,
                           `updated_at` datetime(6) DEFAULT NULL,
                           `user_id` bigint DEFAULT NULL,
                           `mission_type` varchar(50) NOT NULL,
                           `last_reset_date` date DEFAULT NULL,
                           PRIMARY KEY (`id`),
                           UNIQUE KEY `uk_mission_user_type` (`user_id`,`mission_type`),
                           KEY `FKeafrlnxgx8qkdtpw0qax96qu4` (`user_id`),
                           CONSTRAINT `FKeafrlnxgx8qkdtpw0qax96qu4` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `news_article` (
                                `crawled_at` datetime(6) NOT NULL,
                                `news_article_id` bigint NOT NULL AUTO_INCREMENT,
                                `published_at` datetime(6) NOT NULL,
                                `title` varchar(500) DEFAULT NULL,
                                `naver_link` varchar(1200) DEFAULT NULL,
                                `originallink` varchar(1200) DEFAULT NULL,
                                `source_link` varchar(1200) DEFAULT NULL,
                                `description` varchar(2000) DEFAULT NULL,
                                `content_clean` text,
                                `content_raw` text,
                                `image_url` varchar(255) DEFAULT NULL,
                                `category` enum('ECONOMY','IT_SCIENCE','LIFE_CULTURE','POLITICS','SOCIETY','WORLD') DEFAULT NULL,
                                PRIMARY KEY (`news_article_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification` (
                                `deleted` tinyint(1) DEFAULT NULL,
                                `is_read` bit(1) NOT NULL,
                                `created_at` datetime(6) DEFAULT NULL,
                                `notification_id` bigint NOT NULL AUTO_INCREMENT,
                                `updated_at` datetime(6) DEFAULT NULL,
                                `user_id` bigint NOT NULL,
                                `content` text NOT NULL,
                                `title` varchar(255) NOT NULL,
                                PRIMARY KEY (`notification_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification_history` (
                                        `notification_id` bigint NOT NULL AUTO_INCREMENT,
                                        `user_id` bigint NOT NULL,
                                        `title` varchar(255) DEFAULT NULL,
                                        `body` varchar(255) DEFAULT NULL,
                                        `is_read` bit(1) NOT NULL,
                                        `created_at` datetime(6) DEFAULT NULL,
                                        PRIMARY KEY (`notification_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quiz` (
                        `quiz_num` int NOT NULL,
                        `content_id` bigint NOT NULL,
                        `quiz_id` bigint NOT NULL AUTO_INCREMENT,
                        `quiz_category` varchar(255) NOT NULL,
                        `quiz_question` text NOT NULL,
                        `quiz_diff` enum('ADVANCED','BEGINNER','INTERMEDIATE') NOT NULL,
                        PRIMARY KEY (`quiz_id`),
                        KEY `FK5hmbclaf5ppok7iqjucjlvoot` (`content_id`),
                        CONSTRAINT `FK5hmbclaf5ppok7iqjucjlvoot` FOREIGN KEY (`content_id`) REFERENCES `content` (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quiz_choice` (
                               `choice_no` int NOT NULL,
                               `is_correct` tinyint(1) NOT NULL,
                               `quiz_choice_id` bigint NOT NULL AUTO_INCREMENT,
                               `quiz_id` bigint NOT NULL,
                               `choice_text` text NOT NULL,
                               PRIMARY KEY (`quiz_choice_id`),
                               KEY `FKcot8rd2jeicgpqhvtqxgotfjp` (`quiz_id`),
                               CONSTRAINT `FKcot8rd2jeicgpqhvtqxgotfjp` FOREIGN KEY (`quiz_id`) REFERENCES `quiz` (`quiz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quiz_solve` (
                              `is_answer_correct` tinyint(1) NOT NULL,
                              `selected_no` int NOT NULL,
                              `quiz_id` bigint NOT NULL,
                              `quiz_solve_id` bigint NOT NULL AUTO_INCREMENT,
                              `read_content_id` bigint DEFAULT NULL,
                              `solved_at` datetime(6) NOT NULL,
                              `user_id` bigint NOT NULL,
                              PRIMARY KEY (`quiz_solve_id`),
                              UNIQUE KEY `UKclwhihq8g4j23efj0yhe763d4` (`read_content_id`),
                              KEY `FKmlk80xol6ms4c5h7v3b95qo5y` (`user_id`),
                              CONSTRAINT `FKmlk80xol6ms4c5h7v3b95qo5y` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
                              CONSTRAINT `FKqestku312wl3v1wnea2n71iuy` FOREIGN KEY (`read_content_id`) REFERENCES `read_content` (`read_content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `read_content` (
                                `user_id` bigint NOT NULL,
                                `deleted` tinyint(1) DEFAULT NULL,
                                `is_completed` tinyint(1) NOT NULL,
                                `content_id` bigint NOT NULL,
                                `created_at` datetime(6) DEFAULT NULL,
                                `read_at` datetime(6) NOT NULL,
                                `read_content_id` bigint NOT NULL AUTO_INCREMENT,
                                `stay_seconds` bigint DEFAULT NULL,
                                `updated_at` datetime(6) DEFAULT NULL,
                                PRIMARY KEY (`read_content_id`),
                                UNIQUE KEY `uk_read_content_user_content` (`user_id`,`content_id`),
                                KEY `FK6x94hfde309h05vsbh1ga74ph` (`content_id`),
                                KEY `FK7vt6x9w92vwhpau838recjifw` (`user_id`),
                                CONSTRAINT `FK6x94hfde309h05vsbh1ga74ph` FOREIGN KEY (`content_id`) REFERENCES `content` (`content_id`),
                                CONSTRAINT `FK7vt6x9w92vwhpau838recjifw` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refresh_token` (
                                 `deleted` tinyint(1) DEFAULT NULL,
                                 `revoked` bit(1) NOT NULL,
                                 `created_at` datetime(6) DEFAULT NULL,
                                 `expired_at` datetime(6) NOT NULL,
                                 `id` bigint NOT NULL AUTO_INCREMENT,
                                 `token_version` bigint NOT NULL,
                                 `updated_at` datetime(6) DEFAULT NULL,
                                 `user_id` bigint NOT NULL,
                                 `token_value` varchar(255) NOT NULL,
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `UKf95ixxe7pa48ryn1awmh2evt7` (`user_id`),
                                 UNIQUE KEY `UKj5vpttu3uvi6mb0otuea2wrqc` (`token_value`),
                                 CONSTRAINT `FKjtx87i0jvq2svedphegvdwcuy` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reward_data` (
                               `reward_exp` int NOT NULL,
                               `reward_point` int NOT NULL,
                               `id` bigint NOT NULL AUTO_INCREMENT,
                               `reward_item` varchar(255) NOT NULL,
                               PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reward_history` (
                                  `deleted` tinyint(1) DEFAULT NULL,
                                  `exp` int NOT NULL,
                                  `point` int NOT NULL,
                                  `created_at` datetime(6) DEFAULT NULL,
                                  `reward_history_id` bigint NOT NULL AUTO_INCREMENT,
                                  `updated_at` datetime(6) DEFAULT NULL,
                                  `user_id` bigint NOT NULL,
                                  `reason` enum('ATTENDANCE_COMPLETED_THIS_WEEK','ATTENDANCE_COMPLETED_TODAY','MISSION_ACCOMPLISHED_TODAY','QUIZ_ANSWERS','QUIZ_CHALLENGE','READ_THE_CONTENT','WATCH_ADS_COMPLETED') NOT NULL,
                                  PRIMARY KEY (`reward_history_id`),
                                  KEY `FKfy90ln2hbkdbt4wm2bnilgs27` (`user_id`),
                                  CONSTRAINT `FKfy90ln2hbkdbt4wm2bnilgs27` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reward_info_data` (
                                    `id` bigint NOT NULL AUTO_INCREMENT,
                                    `reward_description` text NOT NULL,
                                    `reward_type` varchar(255) NOT NULL,
                                    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_interest` (
                                 `id` bigint NOT NULL AUTO_INCREMENT,
                                 `user_id` bigint NOT NULL,
                                 `interest_field` varchar(50) DEFAULT NULL,
                                 `priority` varchar(20) DEFAULT NULL,
                                 PRIMARY KEY (`id`),
                                 KEY `user_id` (`user_id`),
                                 CONSTRAINT `user_interest_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_interests` (
                                  `id` bigint NOT NULL AUTO_INCREMENT,
                                  `user_id` bigint DEFAULT NULL,
                                  `interest` enum('ECONOMY','IT_SCIENCE','LIFE_CULTURE','POLITICS','SOCIETY','WORLD') NOT NULL,
                                  `priority` enum('ONE_ST_PLACE','THIRD_RD_PLACE','TWO_ND_PLACE') NOT NULL,
                                  PRIMARY KEY (`id`),
                                  KEY `FKdv9fflrh61wyuujfwx2yn1tb4` (`user_id`),
                                  CONSTRAINT `FKdv9fflrh61wyuujfwx2yn1tb4` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
                         `user_id` bigint NOT NULL AUTO_INCREMENT,
                         `name` varchar(255) NOT NULL,
                         `provider` varchar(50) NOT NULL,
                         `provider_id` varchar(255) NOT NULL,
                         `profile_img_file_name` varchar(255) DEFAULT 'lv1_profile.png',
                         `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
                         `status` varchar(20) DEFAULT 'NORMAL',
                         `user_type` varchar(25) NOT NULL DEFAULT 'USER',
                         `count_interests` int NOT NULL DEFAULT '0',
                         `level` varchar(20) NOT NULL DEFAULT 'BEGINNER',
                         `sign_up_complete` tinyint(1) NOT NULL DEFAULT '0',
                         `notification_status` tinyint(1) NOT NULL DEFAULT '0',
                         `point` int NOT NULL DEFAULT '0',
                         `exp` int NOT NULL DEFAULT '0',
                         `count_read_content` int NOT NULL DEFAULT '0',
                         `character_level` varchar(20) NOT NULL DEFAULT 'LEVEL_1',
                         `last_read_date` date DEFAULT NULL,
                         `attendance_count` int NOT NULL DEFAULT '0',
                         `last_login_at` datetime(6) NOT NULL,
                         `deleted` tinyint(1) NOT NULL DEFAULT '0',
                         `created_at` datetime(6) DEFAULT NULL,
                         `updated_at` datetime(6) DEFAULT NULL,
                         `pending_module_level_up` tinyint(1) NOT NULL DEFAULT '0',
                         `apple_refresh_token` varchar(1024) DEFAULT NULL,
                         PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: host.docker.internal    Database: neurous
-- ------------------------------------------------------
-- Server version	8.0.46-0ubuntu0.24.04.5

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Dumping data for table `character_data`
--

LOCK TABLES `character_data` WRITE;
/*!40000 ALTER TABLE `character_data` DISABLE KEYS */;
INSERT INTO `character_data` (`exp`, `level`, `character_image_url`, `character_level`, `character_name`, `level_description`) VALUES (0,1,'https://kr.object.ncloudstorage.com/neurous-registry-bucket/profile/lv1_profile.png','LV1','아메바','단세포 원시 생명체로 아직 글을 읽는게 낯설지만 성장의 씨앗이 싹트는 단계예요.'),(100,2,'https://kr.object.ncloudstorage.com/neurous-registry-bucket/profile/lv2_profile.png','LV2','꼬물물고기','호기심이 생기기 시작했어요. 새로운 글을 만나며 넓은 바다로 뛰어드는 단계예요.'),(500,3,'https://kr.object.ncloudstorage.com/neurous-registry-bucket/profile/lv3_profile.png','LV3','리틀 몽키','지식을 도구처럼 활용하기 시작했어요. 글에 대해 스스로 생각하는 단계예요'),(2000,4,'https://kr.object.ncloudstorage.com/neurous-registry-bucket/profile/lv4_profile.png','LV4','꼬마원시인','배운 지식을 연결해 쓰며 글의 의미를 깊게 이해하기 시작하는 단계예요.'),(6000,5,'https://kr.object.ncloudstorage.com/neurous-registry-bucket/profile/lv5_profile.png','LV5','아인슈타인','글을 이해하는데 그치지 않고 새로운 생각으로 확장하는 능력이 생겼어요.');
/*!40000 ALTER TABLE `character_data` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `reward_data`
--

LOCK TABLES `reward_data` WRITE;
/*!40000 ALTER TABLE `reward_data` DISABLE KEYS */;
INSERT INTO `reward_data` (`reward_exp`, `reward_point`, `id`, `reward_item`) VALUES (40,40,1,'미션달성시'),(5,0,2,'글 읽기 시'),(30,20,3,'퀴즈 정답시'),(10,10,4,'퀴즈 오답시'),(10,5,5,'데일리 출석시'),(30,30,6,'위클리 출석시'),(60,0,7,'광고 시청시'),(40,40,8,'미션달성시'),(5,0,9,'글 읽기 시'),(30,20,10,'퀴즈 정답시'),(10,10,11,'퀴즈 오답시'),(10,5,12,'데일리 출석시'),(30,30,13,'위클리 출석시'),(60,0,14,'광고 시청시'),(40,40,15,'미션달성시'),(5,0,16,'글 읽기 시'),(30,20,17,'퀴즈 정답시'),(10,10,18,'퀴즈 오답시'),(10,5,19,'데일리 출석시'),(30,30,20,'위클리 출석시'),(60,0,21,'광고 시청시');
/*!40000 ALTER TABLE `reward_data` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `reward_info_data`
--

LOCK TABLES `reward_info_data` WRITE;
/*!40000 ALTER TABLE `reward_info_data` DISABLE KEYS */;
INSERT INTO `reward_info_data` (`id`, `reward_description`, `reward_type`) VALUES (1,'경험치를 모아 캐릭터 레벨을 올릴 수 있어요','경험치'),(2,'포인트를 사용해 더 많은 글을 읽을 수 있어요 글 한 편당 30포인트가 필요해요','포인트'),(3,'경험치를 모아 캐릭터 레벨을 올릴 수 있어요','경험치'),(4,'포인트를 사용해 더 많은 글을 읽을 수 있어요 글 한 편당 30포인트가 필요해요','포인트'),(5,'경험치를 모아 캐릭터 레벨을 올릴 수 있어요','경험치'),(6,'포인트를 사용해 더 많은 글을 읽을 수 있어요 글 한 편당 30포인트가 필요해요','포인트');
/*!40000 ALTER TABLE `reward_info_data` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `level_definitions`
--

LOCK TABLES `level_definitions` WRITE;
/*!40000 ALTER TABLE `level_definitions` DISABLE KEYS */;
INSERT INTO `level_definitions` (`id`, `time_guide`, `description`, `level`) VALUES (1,'소요시간 1분','인공지능 기술은 산업과 일상생활에서 빠르게 확산되고 있다. 많은 나라가 인공지능 안전과 신뢰를 높이기 위한 법과 기준을 준비 중이다. 예를 들어 새로운 법의 시행령이 검토되면서 안전과 산업 발전의 균형을 맞추려는 움직임이 있다. 일부 지역에서는 인공지능 서비스의 위험과 책임을 명확히 규정하려는 논의도 진행되고 있다. 이런 움직임은 기술 발전과 사회적 영향 모두를 고려한 것이다.','BEGINNER'),(2,'소요시간 2분','인공지능 기술은 의료, 금융, 일상 서비스 등 여러 분야에서 활용이 늘고 있다. 이런 기술적 성장에 맞춰 각국 정부와 기관은 안전과 책임에 관한 규제 체계를 마련하려 한다. 한국에서도 인공지능 기본법의 시행령이 논의되며 신뢰와 안전 기준을 마련하려는 움직임이 있다. 이 법에는 고위험 인공지능의 책임 범위와 투명성 의무 등이 포함될 전망이다.\n\n해외에서도 인공지능 규제 논의가 활발하다. 일부 국가는 감시 기능이 있는 서비스에 대한 안전 조치를 강화하고 있으며, 다른 곳에서는 기술 혁신과 안전 사이의 균형을 고민한다. 이런 논의는 인공지능이 사회에 미치는 영향을 줄이려는 시도로 볼 수 있다. 문제 해결을 위해 법과 기술 기준을 함께 정비하는 과정이 계속되고 있다.','INTERMEDIATE'),(3,'소요시간 4분','인공지능 기술은 빠르게 발전하면서 산업, 의료, 금융 등 다양한 분야에 적용되고 있다. 이런 기술적 확산은 효율성을 높이는 동시에 새로운 위험과 책임 문제를 불러왔다. 많은 정부와 기관은 인공지능의 활용과 안전을 균형 있게 관리하기 위한 법적·정책적 틀을 마련하고 있다. 한국에서는 인공지능 기본법의 시행령이 준비되며 신뢰 기반의 규제와 산업 육성을 동시에 고려하는 방향으로 논의가 진행되고 있다. 이 법은 기술의 책임과 투명성, 안전 기준을 정하는 데 초점을 맞춘다.\n\n해외에서도 비슷한 흐름이 보인다. 일부 국가는 인공지능의 위험 요소를 줄이기 위한 규제를 도입하고 있으며, 다른 국가들은 혁신을 저해하지 않는 범위에서 조합된 규제 방안을 모색하고 있다. 이러한 논의는 기술 발전을 주도하는 기업과 정부가 함께 참여하는 과정이다. 규제의 방향은 공공 안전, 개인정보 보호, 책임 명확화 등 다양한 요소를 포함하고 있다.\n\n기술 발전과 규제 논의는 서로 긴밀하게 맞물려 있다. 기술이 사회 전반에 영향을 미치는 만큼, 법적 틀과 운영 체계도 함께 진화해야 한다. 다양한 국가의 사례는 규제의 범위와 방식이 서로 다르다는 점을 보여 준다. 예를 들어 일부 지역에서는 위험이 큰 응용 분야에 특별한 기준을 적용하고, 다른 곳에서는 기본적인 운영 규칙을 법으로 정한다. 이런 조치는 인공지능이 안전하고 신뢰할 수 있도록 관리하려는 의도를 반영한다.','ADVANCED');
/*!40000 ALTER TABLE `level_definitions` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-07 10:57:24
