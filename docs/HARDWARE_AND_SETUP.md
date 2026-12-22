# Hardware, Wiring & Raspberry Pi Setup Guide

This guide walks you through buying the parts, wiring a simple infrared (IR) transmitter to a Raspberry Pi, and preparing the Pi to run `mitsubishi-hvac-controller`. No prior electronics experience is required.

> **Important hardware compatibility note (`pigpio`):**
> This project uses `libpigpio.so` for accurate 38 kHz IR timing.
> - **Supported:** Raspberry Pi Zero W, Zero 2 W, 1, 2, 3, and **4** (recommended: Pi 3, Pi 4, or Pi Zero 2 W).
> - **Not supported:** **Raspberry Pi 5** — `pigpio` does not support the Pi 5's new RP1 chip.

---

## 1. Parts List (Shopping List)

Everything except the Raspberry Pi costs just a few euros/dollars total.

| Qty | Component | Specification / Examples | Why you need it |
| --- | --- | --- | --- |
| 1 | **Raspberry Pi** | Pi Zero 2 W, Pi 3, or Pi 4 (not Pi 5) + microSD card (16 GB+) + official power supply | Runs the web server and sends the IR signal |
| 1 | **940 nm IR LED** | 5 mm, **940 nm** wavelength (e.g. `TSAL6200`, `TSAL6400`, or generic 940 nm IR emitter) | Emits the invisible infrared light the Mitsubishi heat pump listens for |
| 1 | **NPN transistor** | `2N2222` / `PN2222`, `2N3904`, `BC547`, or `BC337` | Acts as a fast switch so 5V powers the IR LED for good range (a Pi GPIO pin alone is too weak) |
| 1 | **470 Ω resistor** (R1) | 1/4 W (anything between **330 Ω** and **1 kΩ** works) | Protects the Raspberry Pi's GPIO pin |
| 1 | **47 Ω resistor** (R2) | 1/4 W (anything between **39 Ω** and **100 Ω** works; **100 Ω** is gentler, **39–47 Ω** gives longer range) | Limits current so you don't burn out the IR LED |
| 1 | **Breadboard** (or small perfboard) | Mini solderless breadboard | Lets you assemble and test everything without soldering |
| 3–5 | **Jumper wires** | Female-to-male DuPont wires (plus a couple of male-to-male) | Connects the Raspberry Pi header pins to the breadboard |

> **Tip:** Make sure you get a **940 nm** IR LED (not 850 nm, which is common for night-vision cameras). Almost all AC/TV remotes use 940 nm.

> **Optional (for permanent installation):** A small soldering iron + perfboard, or a tiny enclosure, and heat-shrink tubing or longer 2-wire cable if you want to place the IR LED pointing straight at your indoor heat pump unit while tucking the Pi out of sight.

---

## 2. Know Your Parts Before Wiring

Getting the legs backwards is the #1 mistake when building this circuit. Check both parts carefully:

### IR LED (2 legs)
```text
     ___
    /   \
   |     |  <-- Round top (clear or dark tinted)
   |_____|
    |   |
    |   |  (shorter leg, flat notch on plastic rim) = Cathode (-)
    |
  (longer leg)                                      = Anode (+)
```
- **Long leg** = **Anode (+)** → connects toward the **47 Ω resistor (R2)** and **5V**.
- **Short leg / flat side** = **Cathode (−)** → connects to the transistor's **Collector (C)**.

### NPN Transistor (3 legs) — CHECK YOUR MODEL!
Hold the transistor with the **flat printed face toward you** and the **legs pointing down**:

| Transistor Model | Left Leg | Middle Leg | Right Leg |
| --- | --- | --- | --- |
| **`PN2222` / `2N2222A` (plastic)** | **E** (Emitter) | **B** (Base) | **C** (Collector) |
| **`2N3904`** | **E** (Emitter) | **B** (Base) | **C** (Collector) |
| **`BC547` / `BC337`** | **C** (Collector) | **B** (Base) | **E** (Emitter) |

Notice that `BC547`/`BC337` have **E and C swapped** compared to `PN2222`/`2N3904`! Always double-check the part number printed on the flat face. (If you have a metal-can `2N2222`, check its datasheet for the tab position.)

---

## 3. Raspberry Pi Pins We Use

With the Raspberry Pi's 40-pin header oriented vertically (USB/Ethernet ports at the bottom):

```text
          3.3V  [ 1] [ 2]  5V          <-- Use Pin 2 (5V)
         GPIO2  [ 3] [ 4]  5V
         GPIO3  [ 5] [ 6]  GND         <-- Use Pin 6 (Ground)
         GPIO4  [ 7] [ 8]  GPIO14
           GND  [ 9] [10]  GPIO15
        GPIO17  [11] [12]  GPIO18
        GPIO27  [13] [14]  GND
        GPIO22  [15] [16]  GPIO23      <-- Use Pin 15 (BCM GPIO 22)
           ...  ...  ...   ...
```

We use **3 pins** on the Pi:
1. **Physical Pin 2** → **5V** (powers the IR LED)
2. **Physical Pin 6** → **GND** (Ground)
3. **Physical Pin 15** → **BCM GPIO 22** (default signal pin; configurable via `HVAC_GPIO_PIN`)

> **Important:** Turn the Raspberry Pi **OFF and unplugged** while connecting wires!

---

## 4. Wiring Diagram

```text
   Raspberry Pi                         Breadboard
   ------------                         ----------

   Pin 2 (5V)  ---------[ R2: 47 ohm ]--------(+) IR LED (-)---------+
                                            (long leg) (short leg)   |
                                                                     |
                                                                   [ C ] Collector
   Pin 15 (GPIO 22) ----[ R1: 470 ohm ]--------------------------- [ B ] Base   (NPN transistor)
                                                                   [ E ] Emitter
                                                                     |
   Pin 6 (GND)  -----------------------------------------------------+
```

### Step-by-Step Wiring Checklist

Follow these 5 connections one by one:

1. **Power the IR LED:**
   Connect **Pin 2 (5V)** → one end of **R2 (47 Ω)** → **long leg (+)** of the IR LED.
2. **Connect IR LED to transistor Collector:**
   Connect the **short leg (−)** of the IR LED → **Collector (C)** of the NPN transistor.
3. **Connect GPIO signal to transistor Base:**
   Connect **Pin 15 (GPIO 22)** → one end of **R1 (470 Ω)** → **Base (B)** of the NPN transistor.
4. **Connect transistor Emitter to Ground:**
   Connect **Emitter (E)** of the NPN transistor → **Pin 6 (GND)**.
5. **Double-check before powering on:**
   - Are `5V` (Pin 2) and `GND` (Pin 6) **not** touching directly?
   - Is **R2 (47 Ω)** definitely in series with the IR LED? (Without R2, the LED will burn out instantly.)
   - Is **R1 (470 Ω)** definitely between GPIO 22 and the transistor Base (B)?
   - Are **E** and **C** on the transistor correct for your specific model (`PN2222`/`2N3904` vs `BC547`/`BC337`)?
   - Is the **long leg** of the IR LED facing the **47 Ω resistor / 5V**?

### Aiming & Range Tips
- The **rounded dome tip** of the IR LED points straight at the receiver window on your Mitsubishi indoor unit (just like a TV remote).
- A single 940 nm LED with a 47 Ω resistor typically reaches **5–10+ meters** with clear line of sight.
- **Easy test:** Human eyes cannot see 940 nm IR light, so **point your smartphone camera at the tip of the IR LED** and trigger a command. Many phone **front/selfie cameras** have weaker IR filters and will show a faint purple/white flash when the LED fires! (If nothing shows on the rear camera, try the selfie camera.)

---

## 5. Raspberry Pi Software Configuration

### Step 1: Prepare the OS
1. Flash **Raspberry Pi OS Lite (64-bit)** to your microSD card using **Raspberry Pi Imager**.
   - In Imager's settings, enable **SSH**, set a strong username/password (or preferably your SSH public key), and configure Wi-Fi/country/timezone.
   - Note which OS version you installed:
     ```bash
     grep VERSION_CODENAME /etc/os-release
     ```
     You will see either `bookworm` (Debian 12) or `trixie` (Debian 13).
2. Boot the Pi, connect via SSH, and update packages:
   ```bash
   sudo apt update && sudo apt full-upgrade -y
   ```
3. *(Optional)* Give the Pi a static IP (recommended via a DHCP reservation on your router).

No special `raspi-config` interfaces (SPI/I2C/LIRC/UART) need to be enabled — `libpigpio.so` drives GPIO 22 directly.

### Step 2: Install Java 25 (LTS) and Build Tools

**On Raspberry Pi OS Trixie (Debian 13):**
```bash
sudo apt install -y openjdk-25-jdk maven git
```

**On Raspberry Pi OS Bookworm (Debian 12):**
Bookworm's default `apt` only ships OpenJDK 17, so add the official Eclipse Temurin (Adoptium) repository:
```bash
sudo apt install -y wget apt-transport-https gpg maven git
wget -qO - https://packages.adoptium.net/artifactory/api/gpg/key/public | \
  sudo gpg --dearmor -o /usr/share/keyrings/adoptium.gpg
echo "deb [signed-by=/usr/share/keyrings/adoptium.gpg] https://packages.adoptium.net/artifactory/deb bookworm main" | \
  sudo tee /etc/apt/sources.list.d/adoptium.list
sudo apt update
sudo apt install -y temurin-25-jdk
```

Verify Java 25 is active:
```bash
java -version
# Should print: openjdk version "25..."
```
*(If an older Java version appears, switch it with `sudo update-alternatives --config java` and `sudo update-alternatives --config javac`.)*

### Step 3: Install `libpigpio.so`

**On Raspberry Pi OS Bookworm (Debian 12):**
```bash
sudo apt install -y pigpio
```

**On Raspberry Pi OS Trixie (Debian 13):**
`pigpio` was removed from Trixie's default repositories, so build it from source:
```bash
sudo apt install -y build-essential unzip wget
wget https://github.com/joan2937/pigpio/archive/master.zip
unzip master.zip
cd pigpio-master
make
sudo make install
sudo ldconfig
cd .. && rm -rf pigpio-master master.zip
```

**Verify `libpigpio.so` is installed:**
```bash
ldconfig -p | grep libpigpio
```
You should see a line pointing to `libpigpio.so` (for example `/lib/aarch64-linux-gnu/libpigpio.so` or `/usr/local/lib/libpigpio.so`).

**Important — disable `pigpiod` if it is running:**
Our Java library calls `libpigpio.so` directly (in-process via Java FFM) rather than connecting to a background daemon. Both cannot access the GPIO hardware at the same time:
```bash
sudo systemctl disable --now pigpiod 2>/dev/null || true
```

### Step 4: Build Both Java Projects

```bash
# 1. Build and install the IR control library into the local Maven repo
git clone https://github.com/KimMoritz/hvac-ir-control-java.git
cd hvac-ir-control-java
mvn clean install

# 2. Build the Spring Boot controller JAR
cd ..
git clone https://github.com/KimMoritz/mitsubishi-hvac-controller-java.git
cd mitsubishi-hvac-controller-java
mvn clean package
```

### Step 5: Smoke-Test (Mock First, Then Real IR)

1. **Test without hardware first (`mock` mode):**
   ```bash
   SESSION_COOKIE_SECURE=false HVAC_HSTS_ENABLED=false HVAC_IR_MODE=mock \
     java -jar target/mitsubishi-hvac-controller-2.0.0.jar
   ```
   Look in the startup log for the generated bootstrap admin email/password, stop it with `Ctrl+C`, and remove `./data` if you want a clean DB before production.

2. **Test real IR transmission (requires `sudo` for direct `libpigpio.so` hardware access and `--enable-native-access=ALL-UNNAMED` for Java 25 FFM):**
   ```bash
   sudo SESSION_COOKIE_SECURE=false HVAC_HSTS_ENABLED=false HVAC_IR_MODE=pigpio HVAC_GPIO_PIN=22 \
     java --enable-native-access=ALL-UNNAMED \
     -jar target/mitsubishi-hvac-controller-2.0.0.jar
   ```
   Wait until it starts, log in from another device on your LAN (`http://<pi-ip>:8080`, or via SSH tunnel `ssh -L 8080:127.0.0.1:8080 <user>@<pi-ip>` since it binds to `127.0.0.1` by default!), send a command, and confirm the IR LED flashes / heat pump beeps.

   > **Note:** Because the app binds to `127.0.0.1:8080` by default for security, the quickest way to test from your laptop is an SSH tunnel:
   > `ssh -L 8080:127.0.0.1:8080 <pi-user>@<pi-ip>` and open `http://localhost:8080`.

### Step 6: Run Automatically at Boot (`systemd`)

1. Copy the built JAR to `/opt/hvac-controller/`:
   ```bash
   sudo mkdir -p /opt/hvac-controller /var/lib/hvac-controller
   sudo cp target/mitsubishi-hvac-controller-2.0.0.jar /opt/hvac-controller/hvac-controller.jar
   ```

2. Create a protected environment file `/etc/hvac-controller.env`:
   ```bash
   sudo tee /etc/hvac-controller.env > /dev/null << 'EOF'
   DB_PATH=/var/lib/hvac-controller/hvac-controller.db
   SERVER_ADDRESS=127.0.0.1
   SERVER_PORT=8080
   SESSION_COOKIE_SECURE=true
   HVAC_HSTS_ENABLED=true
   HVAC_IR_MODE=pigpio
   HVAC_GPIO_PIN=22
   APP_ADMIN_USERNAME=admin
   APP_ADMIN_EMAIL=you@example.com
   APP_ADMIN_PASSWORD=replace-with-a-long-unique-password
   EOF
   sudo chmod 600 /etc/hvac-controller.env
   ```
   *(If you omit `APP_ADMIN_PASSWORD`, a random one is printed in `journalctl -u hvac-controller` on first start and you must change it on first login.)*

3. Create the `systemd` unit `/etc/systemd/system/hvac-controller.service`:
   ```ini
   [Unit]
   Description=Mitsubishi HVAC Controller
   After=network-online.target
   Wants=network-online.target

   [Service]
   Type=simple
   EnvironmentFile=/etc/hvac-controller.env
   ExecStart=/usr/bin/java --enable-native-access=ALL-UNNAMED -jar /opt/hvac-controller/hvac-controller.jar
   Restart=on-failure
   RestartSec=5
   NoNewPrivileges=true
   ProtectSystem=strict
   ProtectHome=true
   PrivateTmp=true
   ReadWritePaths=/var/lib/hvac-controller

   [Install]
   WantedBy=multi-user.target
   ```
   > **Why no `User=` line?** `libpigpio.so`'s `gpioInitialise()` requires root privileges to map GPIO/DMA memory. The `systemd` directives above (`ProtectSystem=strict`, `ProtectHome=true`, `PrivateTmp=true`, `ReadWritePaths=...`) still restrict what the service can touch. After your first login, you can optionally remove `APP_ADMIN_PASSWORD` from `/etc/hvac-controller.env`.

4. Enable and start the service:
   ```bash
   sudo systemctl daemon-reload
   sudo systemctl enable --now hvac-controller
   sudo journalctl -u hvac-controller -f
   ```

### Step 7: Put HTTPS in Front of It (Required for Internet Access)

Never expose port `8080` directly to the internet. Install **Caddy** for automatic HTTPS (Let's Encrypt):

```bash
sudo apt install -y caddy
```

Edit `/etc/caddy/Caddyfile`:
```caddy
hvac.example.com {
    reverse_proxy 127.0.0.1:8080
}
```

Reload Caddy and lock down the firewall:
```bash
sudo systemctl reload caddy
sudo apt install -y ufw
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow 22/tcp   # SSH (consider restricting to LAN)
sudo ufw allow 80/tcp   # Let's Encrypt HTTP challenge / redirect
sudo ufw allow 443/tcp  # HTTPS
sudo ufw enable
```

Point your domain's DNS `A` record to your public IP and forward **only ports 80 and 443** on your router to the Raspberry Pi.

*(Even safer alternative to port forwarding: access the Pi over **Tailscale** or **WireGuard** so nothing is exposed to the public internet at all.)*

---

## 6. Troubleshooting

| Symptom | Likely Cause & Fix |
| --- | --- |
| `UnsatisfiedLinkError: libpigpio.so` | `pigpio` isn't installed or not on the linker path. Run `ldconfig -p \| grep libpigpio`, install/build `pigpio`, then `sudo ldconfig`. |
| `pigpio gpioInitialise() failed` | Usually either (a) running without `sudo`/root, (b) `pigpiod` is running (`sudo systemctl disable --now pigpiod`), or (c) running on a **Raspberry Pi 5** (unsupported by `pigpio`). |
| `WARNING: A restricted method in java.lang.foreign.Linker has been called` / native error | Add `--enable-native-access=ALL-UNNAMED` to the `java` command. |
| Phone camera shows **no flash** when sending | Double-check IR LED polarity (long leg → R2 / 5V), transistor pinout (`PN2222`/`2N3904` vs `BC547`/`BC337`), and try your phone's **front/selfie camera**. Confirm `HVAC_IR_MODE=pigpio` and `HVAC_GPIO_PIN` matches your physical pin. |
| LED flashes on camera, but **heat pump ignores it** | Check line of sight and angle (point the rounded tip straight at the AC's receiver). Move closer to test; if closer works, use a smaller R2 (down to 39 Ω) or confirm your LED is **940 nm** (not 850 nm). |
| Cannot connect in browser after logging in | If testing over plain HTTP (`http://...`), `SESSION_COOKIE_SECURE=true` prevents the browser from sending the session cookie. Only set `SESSION_COOKIE_SECURE=false` for temporary local HTTP tests; keep `true` behind HTTPS. |
| `HVAC_GPIO_PIN` different from 22 | Update `HVAC_GPIO_PIN` to the **BCM GPIO number** (not the physical header pin number — e.g., Physical Pin 16 = BCM `23`). |
