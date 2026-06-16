use crate::database::models::BanEntry;
use sqlx::SqlitePool;

pub async fn create_ban(pool: &SqlitePool, ban: &BanEntry) -> anyhow::Result<()> {
    sqlx::query(
        "INSERT INTO bans (target_id, reason, banned_by, banned_at) VALUES (?, ?, ?, ?)"
    )
    .bind(&ban.target_id)
    .bind(&ban.reason)
    .bind(&ban.banned_by)
    .bind(ban.banned_at)
    .execute(pool)
    .await?;
    Ok(())
}

pub async fn get_all_bans(pool: &SqlitePool) -> Vec<BanEntry> {
    sqlx::query_as::<_, (i64, String, String, String, chrono::DateTime<chrono::Utc>)>(
        "SELECT id, target_id, reason, banned_by, banned_at FROM bans ORDER BY banned_at DESC"
    )
    .fetch_all(pool)
    .await
    .unwrap_or_default()
    .into_iter()
    .map(|(id, tid, reason, banned_by, banned_at)| BanEntry {
        id,
        target_id: tid,
        reason,
        banned_by,
        banned_at,
    })
    .collect()
}

pub async fn get_ban(pool: &SqlitePool, target_id: &str) -> Option<BanEntry> {
    sqlx::query_as::<_, (i64, String, String, String, chrono::DateTime<chrono::Utc>)>(
        "SELECT id, target_id, reason, banned_by, banned_at FROM bans WHERE target_id = ?"
    )
    .bind(target_id)
    .fetch_optional(pool)
    .await
    .ok()?
    .map(|(id, tid, reason, banned_by, banned_at)| BanEntry {
        id,
        target_id: tid,
        reason,
        banned_by,
        banned_at,
    })
}

pub async fn delete_ban(pool: &SqlitePool, target_id: &str) -> anyhow::Result<()> {
    sqlx::query("DELETE FROM bans WHERE target_id = ?")
        .bind(target_id)
        .execute(pool)
        .await?;
    Ok(())
}
