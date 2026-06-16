use std::collections::HashMap;
use serde_json::Value;

#[derive(Debug, Clone)]
pub struct I18n {
    translations: HashMap<String, Value>,
    current_lang: String,
}

impl I18n {
    pub fn new(lang: &str) -> Self {
        let mut i18n = Self {
            translations: HashMap::new(),
            current_lang: lang.to_string(),
        };
        i18n.load(lang);
        i18n
    }

    pub fn load(&mut self, lang: &str) -> bool {
        let path = format!("i18n/{}.json", lang);
        let content = match std::fs::read_to_string(&path) {
            Ok(c) => c,
            Err(_) => return false,
        };
        let map: HashMap<String, Value> = match serde_json::from_str(&content) {
            Ok(m) => m,
            Err(_) => return false,
        };
        self.translations = map;
        self.current_lang = lang.to_string();
        true
    }

    pub fn t(&self, key: &str) -> String {
        self.translations
            .get(key)
            .and_then(|v| v.as_str())
            .map(|s| s.to_string())
            .unwrap_or_else(|| key.to_string())
    }

    pub fn t_with_args(&self, key: &str, args: &[(&str, &str)]) -> String {
        let mut text = self.t(key);
        for (k, v) in args {
            text = text.replace(&format!("{{{}}}", k), v);
        }
        text
    }

    pub fn set_language(&mut self, lang: &str) -> bool {
        if self.load(lang) {
            self.current_lang = lang.to_string();
            true
        } else {
            false
        }
    }

    pub fn current_lang(&self) -> &str {
        &self.current_lang
    }
}
