use crate::database::models::PlayerLink;
use sqlx::SqlitePool;

pub async fn create_link(pool: &SqlitePool, link: &PlayerLink) -> anyhow::Result<()> {
    sqlx::query(
        "INSERT INTO player_links (discord_id, minecraft_uuid, minecraft_username, linked_at) VALUES (?, ?, ?, ?)"
    )
    .bind(&link.discord_id)
    .bind(&link.minecraft_uuid)
    .bind(&link.minecraft_username)
    .bind(link.linked_at)
    .execute(pool)
    .await?;
    Ok(())
}

pub async fn get_link_by_discord(pool: &SqlitePool, discord_id: &str) -> Option<PlayerLink> {
    sqlx::query_as::<_, (String, String, String, chrono::DateTime<chrono::Utc>)>(
        "SELECT discord_id, minecraft_uuid, minecraft_username, linked_at FROM player_links WHERE discord_id = ?"
    )
    .bind(discord_id)
    .fetch_optional(pool)
    .await
    .ok()?
    .map(|(did, mid, mname, lat)| PlayerLink {
        discord_id: did,
        minecraft_uuid: mid,
        minecraft_username: mname,
        linked_at: lat,
    })
}

pub async fn get_link_by_minecraft(pool: &SqlitePool, uuid: &str) -> Option<PlayerLink> {
    sqlx::query_as::<_, (String, String, String, chrono::DateTime<chrono::Utc>)>(
        "SELECT discord_id, minecraft_uuid, minecraft_username, linked_at FROM player_links WHERE minecraft_uuid = ?"
    )
    .bind(uuid)
    .fetch_optional(pool)
    .await
    .ok()?
    .map(|(did, mid, mname, lat)| PlayerLink {
        discord_id: did,
        minecraft_uuid: mid,
        minecraft_username: mname,
        linked_at: lat,
    })
}

pub async fn delete_link(pool: &SqlitePool, discord_id: &str) -> anyhow::Result<()> {
    sqlx::query("DELETE FROM player_links WHERE discord_id = ?")
        .bind(discord_id)
        .execute(pool)
        .await?;
    Ok(())
}
