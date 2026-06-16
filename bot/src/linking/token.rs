use rand::Rng;

pub fn generate() -> String {
    const CHARSET: &[u8] = b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    let mut rng = rand::thread_rng();
    (0..20)
        .map(|_| {
            let idx = rng.gen_range(0..CHARSET.len());
            CHARSET[idx] as char
        })
        .collect()
}

pub fn validate_format(token: &str) -> bool {
    if token.len() != 20 {
        return false;
    }
    token.chars().all(|c| c.is_ascii_alphanumeric())
}
