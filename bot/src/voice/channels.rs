use std::collections::HashMap;

pub struct ChannelPool {
    pub category_id: Option<u64>,
    pub guild_id: u64,
    pub pool: HashMap<String, u64>,
    pub used_channels: Vec<u64>,
    pub max_channels: usize,
}

impl ChannelPool {
    pub fn new(guild_id: u64, category_id: Option<u64>) -> Self {
        Self {
            category_id,
            guild_id,
            pool: HashMap::new(),
            used_channels: Vec::new(),
            max_channels: 50,
        }
    }

    pub fn get_channel(&self, group_id: &str) -> Option<u64> {
        self.pool.get(group_id).copied()
    }

    pub fn assign_channel(&mut self, group_id: String, channel_id: u64) {
        self.pool.insert(group_id, channel_id);
        if !self.used_channels.contains(&channel_id) {
            self.used_channels.push(channel_id);
        }
    }

    pub fn release_group(&mut self, group_id: &str) {
        self.pool.remove(group_id);
    }

    pub fn release_channel(&mut self, channel_id: u64) {
        self.used_channels.retain(|&c| c != channel_id);
        self.pool.retain(|_, &mut v| v != channel_id);
    }

    pub fn available(&self) -> bool {
        self.used_channels.len() < self.max_channels
    }

    pub fn unused_channels(&self) -> Vec<u64> {
        self.used_channels
            .iter()
            .filter(|ch| !self.pool.values().any(|v| v == *ch))
            .copied()
            .collect()
    }

    pub fn cleanup_empty(&mut self) {
        let to_remove: Vec<u64> = self.unused_channels();
        for ch in to_remove {
            self.used_channels.retain(|&c| c != ch);
        }
    }

    pub fn channel_count(&self) -> usize {
        self.used_channels.len()
    }
}
