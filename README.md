# LockFocusBot 🧠🔒

A powerful productivity and anti-distraction Telegram Bot built with **Spring Boot** and **Java**. 

Unlike typical Pomodoro timers, LockFocusBot enforces discipline: if you fail to respond to random check-ins during your focus session, it **blocks distracting websites directly at the OS level** (by modifying the Windows `hosts` file). To regain access, you must answer a randomly generated quiz question correctly.

## 🚀 Key Features

* **Custom Focus Sessions:** Start a focus mode for a specific duration (e.g., `/focus 45`).
* **Random Check-ins:** The bot sends unpredictable "Are you working?" prompts during your session to ensure you haven't left your desk.
* **Strict Penalty System (Strikes):** 
  * Miss 1 check-in = Warning.
  * Miss 2 check-ins = Websites (Instagram, YouTube, etc.) are instantly blocked.
* **OS-Level Blocking:** Modifies the system `hosts` file to block domains routing them to `127.0.0.1`.
* **Knowledge-Based Unlocking:** Once blocked, you must type `/unlock` and correctly answer a multiple-choice question to regain access. Wrong answers result in a 5-minute cooldown.

## 🛠️ Tech Stack

* **Language:** Java 21
* **Framework:** Spring Boot 3.x
* **Database:** PostgreSQL & Hibernate (Spring Data JPA)
* **Bot API:** TelegramBots API (Long Polling)
* **Scheduling:** Spring `@Scheduled` tasks
* **OS Interaction:** Java NIO (`java.nio.file.Files`) for modifying OS files.

## ⚙️ Prerequisites

To run this project locally, you need:
1. **Java 21+** installed.
2. **PostgreSQL** running locally.
3. **Administrator Privileges** (required for the application to modify the `hosts` file).
4. A Telegram Bot Token (from [@BotFather](https://t.me/BotFather)).

## 📥 Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone [https://github.com/IslamNizami/focuslock-telegram-bot.git](https://github.com/IslamNizami/focuslock-telegram-bot.git)
   cd focuslock-telegram-bot

   Database Setup:
Create a PostgreSQL database named focus_db:

SQL
CREATE DATABASE focus_db;
Configure Properties:
Create a file named application.properties in the src/main/resources/ directory and add the following details:

Properties
spring.application.name=LockFocusBot
server.port=8081

spring.datasource.url=jdbc:postgresql://localhost:5432/focus_db
spring.datasource.username=YOUR_DB_USERNAME
spring.datasource.password=YOUR_DB_PASSWORD
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

bot.token=YOUR_TELEGRAM_BOT_TOKEN
bot.username=YOUR_BOT_USERNAME

focus.blocked-domains=instagram.com,[www.instagram.com](https://www.instagram.com),tiktok.com,[www.tiktok.com](https://www.tiktok.com),youtube.com,[www.youtube.com](https://www.youtube.com)
Run the Application:
Important: You must run your IDE or Command Line as an Administrator for the bot to successfully block websites.

