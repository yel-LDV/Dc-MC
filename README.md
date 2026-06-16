# botMaster

Puente bidireccional Discord ↔ Minecraft con voz por proximidad, sistema de vínculos de cuentas, y más.

## Arquitectura

```
┌─────────────────────────────────────────────────────────────────┐
│                         botMaster                               │
│  ┌──────────────────────┐      ┌──────────────────────────┐   │
│  │     Discord Bot       │      │    Minecraft Plugin      │   │
│  │       (Rust)          │◄────►│       (Java)              │   │
│  │                       │  WS  │                          │   │
│  │  • Slash Commands     │      │  • Chat Bridge           │   │
│  │  • Embed Messages     │      │  • Player Events         │   │
│  │  • Voice Management    │      │  • Sound/Particles       │   │
│  │  • TUI Console         │      │  • Proximity Voice        │   │
│  └──────────────────────┘      └──────────────────────────┘   │
│           │                              │                      │
│           └──────────┬───────────────────┘                      │
│                      │                                          │
│              ┌──────▼──────┐                                   │
│              │  SQLite DB   │                                   │
│              │ player_links │                                   │
│              │    bans      │                                   │
│              └─────────────┘                                   │
└─────────────────────────────────────────────────────────────────┘
```

## Características

- **Puente de Chat Bidireccional** - Mensajes entre Discord y Minecraft en tiempo real
- **Voz por Proximidad** - Canales de voz dinámicos basados en distancia
- **Sistema de Vínculos** - Vincula cuentas Discord con cuentas Minecraft
- **Efectos de Sonido y Partículas** - Envía efectos desde Discord a Minecraft
- **Consola TUI** - Interfaz de terminal con logs en tiempo real
- **Soporte Multi-version** - Minecraft 1.8.8 hasta 1.21+
- **API Extensible** - Desarrolla plugins que integren con botMaster
- **Internationalización** - Español e Inglés incluidos

---

## Requisitos

### Bot Rust

- Rust 1.70+ (edición 2021)
- OpenSSL, pkg-config (Linux)
- Para compilación ARM64: `gcc-aarch64-linux-gnu`

### Plugin Java

- JDK 8, 11, 17 o 21
- Spigot, Paper o Purpur 1.8.8 - 1.21+
- ProtocolLib (descarga desde https://www.spigotmc.org/resources/protocollib.1997/)

### Redis (opcional, para clustering futuro)

- Redis 6.0+ (no usado actualmente, preparado para escalar)

---

## Compilación

### Bot Rust

```bash
cd bot/
cargo build --release
```

**Output:** `bot/target/release/botmaster`

**Para ARM64 (Raspberry Pi):**
```bash
cargo build --release --target aarch64-unknown-linux-gnu
```

### Plugin Java

```bash
cd plugin/
./gradlew :botMaster:shadowJar
```

**Outputs:**
- `plugin/botMaster/build/libs/botMaster-<version>-all.jar` (plugin principal)
- `plugin/botMaster-api/build/libs/botMaster-api-<version>.jar` (API)

---

## Instalación

### 1. Bot Rust

1. Copia el binario compilado a tu servidor:
   ```bash
   cp bot/target/release/botmaster /opt/botmaster/
   ```

2. Crea el directorio de datos:
   ```bash
   mkdir -p /opt/botmaster/data
   ```

3. Ejecuta una vez para generar config por defecto:
   ```bash
   cd /opt/botmaster
   ./botmaster
   ```

4. Edita `data/config.json` con tu configuración

### 2. Plugin Minecraft

1. Detén el servidor

2. Descarga **ProtocolLib** y colócalo en `plugins/`

3. Copia el JAR del plugin a `plugins/`:
   ```bash
   cp plugin/botMaster/build/libs/botMaster-*-all.jar plugins/botMaster.jar
   ```

4. Inicia el servidor para generar configuración

5. Edita `plugins/botMaster/config.json`

### 3. Configuración del Bot en Discord

1. Ve a https://discord.com/developers/applications
2. Crea una nueva aplicación
3. En "Bot":
   - Activar **Message Content Intent**
   - Copiar el **Token** del bot
4. En "OAuth2 > URL Generator":
   - Seleccionar scopes: `bot`, `applications.commands`
   - Seleccionar permisos: `Send Messages`, `Embed Links`, `Manage Channels`
5. Usar la URL generada para añadir el bot a tu servidor

---

## Configuración

### Bot (`bot/data/config.json`)

```json
{
  "discord_token": "YOUR_BOT_TOKEN_HERE",
  "websocket_port": 9000,
  "websocket_auth_timeout_secs": 10,
  "voice_default_range": 30.0,
  "token_expiry_seconds": 300,
  "language": "en",
  "shared_secret": "change_me_to_random_secret",
  "guild_id": 123456789012345678,
  "chat_channel_id": 123456789012345678,
  "linking_channel_id": null,
  "voice_category_id": 123456789012345678,
  "console": {
    "log_level": "info",
    "log_file": "data/botmaster.log",
    "logs_buffer_size": 1000,
    "ui_poll_interval_ms": 100
  },
  "timing": {
    "discord_startup_delay_secs": 1,
    "cleanup_interval_secs": 30
  }
}
```

| Campo | Tipo | Default | Descripción |
|-------|------|---------|-------------|
| `discord_token` | String | - | Token del bot de Discord (requerido) |
| `websocket_port` | u16 | 9000 | Puerto del servidor WebSocket |
| `websocket_auth_timeout_secs` | u64 | 10 | Timeout para autenticación WS |
| `voice_default_range` | f64 | 30.0 | Rango de voz por proximidad (bloques) |
| `token_expiry_seconds` | u64 | 300 | Validez del token de vínculo (segundos) |
| `language` | String | "en" | Idioma (en/es) |
| `shared_secret` | String | - | Secreto compartido para WS (usar uno aleatorio) |
| `guild_id` | Option<u64> | None | ID del servidor Discord |
| `chat_channel_id` | Option<u64> | None | Canal para chat de MC |
| `linking_channel_id` | Option<u64> | None | Canal para vínculos |
| `voice_category_id` | Option<u64> | None | Categoría para canales de voz |
| `console.log_level` | String | "info" | Nivel de log |
| `console.log_file` | String | "data/botmaster.log" | Archivo de log |
| `console.logs_buffer_size` | usize | 1000 | Tamaño del buffer de logs |
| `console.ui_poll_interval_ms` | u64 | 100 | Intervalo de refresco TUI |
| `timing.discord_startup_delay_secs` | u64 | 1 | Delay antes de conectar a Discord |
| `timing.cleanup_interval_secs` | u64 | 30 | Intervalo de limpieza de tokens |

### Plugin (`plugins/botMaster/config.json`)

```json
{
  "bot-host": "localhost",
  "bot-port": 9000,
  "secret-token": "change_me_to_random_secret",
  "server-name": "Minecraft Server",
  "chat-bridge": true,
  "cancel-chat": false,
  "heartbeat_interval_ticks": 600,
  "heartbeat_delay_ticks": 100,
  "cleanup_interval_ticks": 1200,
  "cleanup_delay_ticks": 200,
  "max_reconnect_delay_secs": 60,
  "send_queue_capacity": 1000,
  "link_timeout_ms": 60000
}
```

| Campo | Tipo | Default | Descripción |
|-------|------|---------|-------------|
| `bot-host` | String | "localhost" | Host del bot WebSocket |
| `bot-port` | int | 9000 | Puerto del bot WebSocket |
| `secret-token` | String | - | Debe coincidir con `shared_secret` del bot |
| `server-name` | String | "Server" | Nombre del servidor Minecraft |
| `chat-bridge` | boolean | true | Habilitar puente de chat |
| `cancel-chat` | boolean | false | Cancelar chat MC después de enviar |
| `heartbeat_interval_ticks` | int | 600 | Intervalo de heartbeat (ticks) |
| `heartbeat_delay_ticks` | int | 100 | Delay inicial de heartbeat |
| `cleanup_interval_ticks` | int | 1200 | Intervalo de limpieza (ticks) |
| `cleanup_delay_ticks` | int | 200 | Delay inicial de limpieza |
| `max_reconnect_delay_secs` | int | 60 | Delay máximo de reconexión |
| `send_queue_capacity` | int | 1000 | Capacidad de cola de envío |
| `link_timeout_ms` | long | 60000 | Timeout de vínculo (ms) |

---

## Comandos

### Discord (Slash Commands)

| Comando | Opciones | Descripción |
|---------|---------|-------------|
| `/vincular` | `<token>` | Vincular cuenta Minecraft |
| `/desvincular` | - | Desvincular cuenta |
| `/perfil` | - | Ver perfil vinculado |
| `/list` | - | Listar jugadores online |

### Minecraft (Plugin)

| Comando | Aliases | Permiso | Descripción |
|---------|---------|---------|-------------|
| `/botmaster vincular` | `/bm`, `/bot` | - | Generar token de vínculo |
| `/botmaster desvincular` | - | - | Desvincular Discord |
| `/botmaster reconectar` | - | botmaster.admin | Reconectar al bot |
| `/botmaster estado` | - | botmaster.admin | Ver estado |
| `/proximidad on` | `/proximity`, `/vc` | - | Activar voz proximity |
| `/proximidad off` | - | - | Desactivar voz proximity |
| `/proximidad range <n>` | - | - | Cambiar rango |

### Consola TUI (Bot)

| Comando | Descripción |
|---------|-------------|
| `help` | Mostrar ayuda |
| `status` | Estado del bot |
| `reload` | Recargar configuración |
| `players` | Jugadores online |
| `servers` | Servidores conectados |
| `say <msg>` | Enviar mensaje al chat |
| `broadcast <msg>` | Broadcast a todos |
| `ban <player> <reason>` | Banear jugador |
| `unban <player>` | Desbanear |
| `bans` | Lista de bans |
| `voice status` | Estado de voz |
| `voice cleanup` | Limpiar canales |
| `stop [--force]` | Apagar bot |
| `clear` | Limpiar pantalla |
| `log <level>` | Cambiar nivel de log |

---

## Permisos del Plugin

| Permiso | Descripción | Default |
|---------|-------------|---------|
| `botmaster.admin` | Comandos de administración | op |
| `botmaster.link` | Comandos de vínculo | todos |

---

## Sistema de Vínculo de Cuentas

### Flujo Completo

```
1. Usuario en Minecraft:
   /botmaster vincular
                    │
                    ▼
2. Plugin envía LinkRequest al Bot
                    │
                    ▼
3. Bot genera token (20 caracteres alfanuméricos)
   Guarda en memoria con timestamp
                    │
                    ▼
4. Plugin recibe ExecuteCommand:
   tellraw <player> {"text":"Tu token: XXXXXXXXXXXXXXXXXXXX"}
                    │
                    ▼
5. Usuario copia el token y va a Discord
                    │
                    ▼
6. Usuario ejecuta en Discord:
   /vincular XXXXXXXXXXXXXXXXXXXX
                    │
                    ▼
7. Bot valida token:
   - ¿Existe? ¿No expiró? ¿No usado?
                    │
                    ▼
8. Bot crea vínculo en SQLite
   (discord_id, minecraft_uuid, username)
                    │
                    ▼
9. Bot envía LinkSuccess a todos los plugins
                    │
                    ▼
10. Plugin marca vínculo como completo
```

---

## Voz por Proximidad

El sistema crea canales de voz dinámicos basados en la distancia entre jugadores:

1. Jugador activa `/proximidad on`
2. Plugin envía posición al bot cada vez que se mueve
3. Bot agrupa jugadores cercanos (según `voice_default_range`)
4. Jugadores en el mismo grupo se mueven al mismo canal de voz
5. Cuando se alejan, se mueven a canales separados

### Configuración

- `voice_default_range`: Distancia en bloques para agrupar
- `voice_category_id`: Categoría donde se crean los canales temporales

---

## Protocolo WebSocket

### Mensajes Plugin → Bot

| Tipo | Datos | Descripción |
|------|-------|-------------|
| `PlayerChat` | username, uuid, message, serverName, prefix | Chat de Minecraft |
| `PlayerJoin` | username, uuid, serverName | Jugador entró |
| `PlayerLeave` | username, uuid | Jugador salió |
| `PlayerPosition` | uuid, x, y, z, yaw, pitch, world | Posición del jugador |
| `LinkRequest` | token, uuid, username | Solicitud de vínculo |
| `ConsoleResult` | command, result | Resultado de comando |
| `Heartbeat` | timestamp | Keepalive |
| `Auth` | token | Autenticación inicial |

### Mensajes Bot → Plugin

| Tipo | Datos | Descripción |
|------|-------|-------------|
| `DiscordMessage` | channel_id, content, username, avatar_url | Mensaje de Discord |
| `ExecuteSound` | uuid, sound, volume, pitch | Reproducir sonido |
| `ExecuteParticles` | uuid, particle, x, y, z, count, offsetX... | Spawn partículas |
| `LinkSuccess` | token, discord_id | Confirmación de vínculo |
| `VoiceChannelMove` | uuid, x, y, z, yaw, pitch | Mover jugador |
| `ExecuteCommand` | command | Ejecutar comando |
| `HeartbeatAck` | - | Acknowledgement |

---

## API para Desarrolladores

### BotMasterAPI

```java
// Obtener la instancia de la API
BotMasterAPI api = BotMasterAPI.get();

// Verificar vínculo
boolean linked = api.isLinked(uuid);
Optional<String> discordId = api.getDiscordId(uuid);
Optional<String> mcUuid = api.getMinecraftUuid(discordId);

// Enviar mensaje a Discord
api.sendMessageToDiscord(channelId, "¡Hola desde Minecraft!");

// Efectos en jugador
api.sendSoundToPlayer(player, "entity.experience_orb.pickup", 1.0f, 1.0f);
api.sendParticles(player, "heart", 10);

// Estado de voz
boolean inVoice = api.isPlayerInVoice(player);
```

### VoiceAPI

```java
VoiceAPI.setProximityEnabled(player, true);
boolean enabled = VoiceAPI.isProximityEnabled(player);
double range = VoiceAPI.getVoiceRange(player);
VoiceAPI.setVoiceRange(player, 50.0);
```

### Eventos

```java
// LinkEvent
@EventHandler
public void onLink(LinkEvent event) {
    if (event.getType() == LinkEvent.Type.LINK) {
        // Jugador vinculado
        String mcUuid = event.getMinecraftUuid();
        String discordId = event.getDiscordId();
    }
}

// DiscordMessageEvent
@EventHandler
public void onDiscordMessage(DiscordMessageEvent event) {
    String channelId = event.getChannelId();
    String content = event.getContent();
    String username = event.getUsername();
}
```

---

## Base de Datos

### SQLite (`bot/data/botmaster.db`)

**Tabla: player_links**
```sql
CREATE TABLE player_links (
    discord_id TEXT PRIMARY KEY,
    minecraft_uuid TEXT NOT NULL UNIQUE,
    minecraft_username TEXT NOT NULL,
    linked_at TEXT NOT NULL
);
```

**Tabla: bans**
```sql
CREATE TABLE bans (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    target_id TEXT NOT NULL UNIQUE,
    reason TEXT NOT NULL,
    banned_by TEXT NOT NULL,
    banned_at TEXT NOT NULL
);
```

---

## Estructura del Proyecto

```
botMaster/
├── bot/                           # Bot Discord (Rust)
│   ├── src/
│   │   ├── main.rs               # Entry point
│   │   ├── config.rs             # Gestión de configuración
│   │   ├── console/              # TUI (app, ui, commands)
│   │   ├── database/             # SQLite (bans, links, models)
│   │   ├── discord/              # Cliente (client, commands, messaging)
│   │   ├── i18n/                 # Sistema de traducciones
│   │   ├── linking/              # Sistema de vínculos
│   │   ├── voice/                # Voz por proximidad
│   │   └── websocket/            # Servidor WS (server, handler, protocol)
│   ├── i18n/                     # Traducciones
│   │   ├── en.json               # Inglés
│   │   └── es.json               # Español
│   └── Cargo.toml
├── plugin/                         # Plugin Minecraft (Java)
│   ├── botMaster/                  # Módulo principal
│   │   └── src/main/java/com/botmaster/
│   │       ├── BotMasterPlugin.java
│   │       ├── commands/          # Comandos MC
│   │       ├── compatibility/     # Adaptadores de versión
│   │       ├── linking/          # Gestor de vínculos
│   │       ├── listeners/        # Escuchas de eventos
│   │       └── websocket/        # Cliente WS
│   ├── botMaster-api/             # API pública
│   ├── botMaster-common/          # Protocolo compartido
│   └── pluginExample/             # Plugin ejemplo
├── .github/
│   └── workflows/                # CI/CD
│       ├── build-bot.yml
│       └── build-plugin.yml
└── README.md
```

---

## CI/CD

### GitHub Actions

**Build Bot:**
- Compila en x86_64 y ARM64
- Genera artifact `.tar.gz` con binario + i18n

**Build Plugin:**
- Compila en JDK 8, 11, 17, 21
- Genera JARs del plugin y API

---

## Troubleshooting

### Bot no conecta a Discord
- Verificar que `discord_token` es válido
- Confirmar que el bot tiene **Message Content Intent** habilitado

### Plugin no conecta al Bot
- Verificar que `bot-host` y `bot-port` coinciden
- Confirmar que `secret-token` = `shared_secret`

### No hay mensajes en Discord
- Verificar que `chat_channel_id` está configurado
- Confirmar que el bot tiene permisos en ese canal

### Vínculo no funciona
- El token expira en `token_expiry_seconds` (default 5 min)
- Ver logs del bot para errores

---

## Licencia

MIT License - Ver LICENSE para más detalles.

---

## Enlaces

- Discord API: https://discord.com/developers/docs
- Serenity (Rust): https://github.com/serenity-rs/serenity
- Spigot API: https://www.spigotmc.org/wiki/spigot-what-is-it.43/
- ProtocolLib: https://www.spigotmc.org/resources/protocollib.1997/
