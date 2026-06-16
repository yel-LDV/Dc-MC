use std::sync::Arc;
use std::sync::atomic::Ordering;
use crossterm::event::{KeyCode, KeyEvent, KeyModifiers};
use crate::AppState;
use crate::console::commands::CommandExecutor;
use chrono::Utc;

#[derive(Debug, Clone)]
pub struct LogEntry {
    pub timestamp: chrono::DateTime<Utc>,
    pub level: LogLevel,
    pub message: String,
    pub target: String,
}

#[derive(Debug, Clone, PartialEq)]
pub enum LogLevel {
    Trace,
    Debug,
    Info,
    Warn,
    Error,
}

impl LogLevel {
    pub fn as_str(&self) -> &'static str {
        match self {
            LogLevel::Trace => "TRACE",
            LogLevel::Debug => "DEBUG",
            LogLevel::Info => "INFO",
            LogLevel::Warn => "WARN",
            LogLevel::Error => "ERROR",
        }
    }
}

pub struct App {
    pub state: Arc<AppState>,
    pub input: String,
    pub cursor_pos: usize,
    pub history: Vec<String>,
    pub history_idx: Option<usize>,
    pub suggestions: Vec<String>,
    pub suggestion_idx: Option<usize>,
    pub logs_scroll: usize,
    pub executor: CommandExecutor,
}

impl App {
    pub fn new(state: Arc<AppState>) -> Self {
        let executor = CommandExecutor::new(state.clone());
        Self {
            state,
            input: String::new(),
            cursor_pos: 0,
            history: Vec::new(),
            history_idx: None,
            suggestions: Vec::new(),
            suggestion_idx: None,
            logs_scroll: 0,
            executor,
        }
    }

    pub fn handle_key(&mut self, key: KeyEvent) -> bool {
        match key.code {
            KeyCode::Char(c) => {
                if key.modifiers == KeyModifiers::NONE || key.modifiers == KeyModifiers::SHIFT {
                    self.input.insert(self.cursor_pos, c);
                    self.cursor_pos += 1;
                    self.update_suggestions();
                }
                true
            }
            KeyCode::Backspace => {
                if self.cursor_pos > 0 {
                    self.cursor_pos -= 1;
                    self.input.remove(self.cursor_pos);
                    self.update_suggestions();
                }
                true
            }
            KeyCode::Delete => {
                if self.cursor_pos < self.input.len() {
                    self.input.remove(self.cursor_pos);
                    self.update_suggestions();
                }
                true
            }
            KeyCode::Left => {
                if self.cursor_pos > 0 {
                    self.cursor_pos -= 1;
                }
                true
            }
            KeyCode::Right => {
                if self.cursor_pos < self.input.len() {
                    self.cursor_pos += 1;
                }
                true
            }
            KeyCode::Home => {
                self.cursor_pos = 0;
                true
            }
            KeyCode::End => {
                self.cursor_pos = self.input.len();
                true
            }
            KeyCode::Enter => {
                self.submit_command();
                true
            }
            KeyCode::Up => {
                self.navigate_history(-1);
                true
            }
            KeyCode::Down => {
                self.navigate_history(1);
                true
            }
            KeyCode::Tab => {
                self.complete_suggestion();
                true
            }
            KeyCode::Esc => {
                return false;
            }
            KeyCode::PageUp => {
                self.logs_scroll = self.logs_scroll.saturating_add(10);
                true
            }
            KeyCode::PageDown => {
                self.logs_scroll = self.logs_scroll.saturating_sub(10);
                true
            }
            _ => true,
        }
    }

    fn submit_command(&mut self) {
        let input = self.input.trim().to_string();
        if input.is_empty() {
            return;
        }

        self.history.push(input.clone());
        self.history_idx = None;

        let entry = LogEntry {
            timestamp: Utc::now(),
            level: LogLevel::Info,
            message: format!("> {}", input),
            target: "console".to_string(),
        };
        self.state.logs.write().unwrap().push_back(entry);

        match self.executor.execute(&input) {
            Ok(result) => {
                if !result.is_empty() {
                    let entry = LogEntry {
                        timestamp: Utc::now(),
                        level: LogLevel::Info,
                        message: result,
                        target: "console".to_string(),
                    };
                    self.state.logs.write().unwrap().push_back(entry);
                }
            }
            Err(e) => {
                let entry = LogEntry {
                    timestamp: Utc::now(),
                    level: LogLevel::Error,
                    message: format!("Error: {}", e),
                    target: "console".to_string(),
                };
                self.state.logs.write().unwrap().push_back(entry);
            }
        }

        self.input.clear();
        self.cursor_pos = 0;
        self.suggestions.clear();
        self.logs_scroll = 0;
    }

    fn update_suggestions(&mut self) {
        self.suggestions = CommandExecutor::get_suggestions(&self.input);
        self.suggestion_idx = if self.suggestions.is_empty() {
            None
        } else {
            Some(0)
        };
    }

    fn navigate_history(&mut self, delta: isize) {
        if self.history.is_empty() {
            return;
        }

        match self.history_idx {
            Some(idx) => {
                let new_idx = if delta < 0 {
                    idx.saturating_sub(1)
                } else {
                    (idx + 1).min(self.history.len() - 1)
                };
                self.history_idx = Some(new_idx);
                self.input = self.history[new_idx].clone();
                self.cursor_pos = self.input.len();
            }
            None => {
                if delta < 0 {
                    self.history_idx = Some(self.history.len() - 1);
                    self.input = self.history.last().unwrap().clone();
                    self.cursor_pos = self.input.len();
                }
            }
        }
    }

    fn complete_suggestion(&mut self) {
        if self.suggestions.is_empty() {
            return;
        }
        let suggestion = &self.suggestions[0];
        self.input = suggestion.clone();
        self.cursor_pos = self.input.len();
        self.suggestions.clear();
    }

    pub fn get_filtered_logs(&self) -> Vec<LogEntry> {
        let logs = self.state.logs.read().unwrap();
        let all: Vec<LogEntry> = logs.iter().cloned().collect();
        drop(logs);

        let scroll = if self.logs_scroll >= all.len() {
            0
        } else {
            self.logs_scroll
        };

        all.into_iter().skip(scroll).collect()
    }
}

pub fn run_tui(state: Arc<AppState>) -> anyhow::Result<()> {
    crossterm::terminal::enable_raw_mode()?;
    let mut stdout = std::io::stdout();
    crossterm::execute!(stdout, crossterm::terminal::EnterAlternateScreen)?;

    let mut terminal = ratatui::init();
    let mut app = App::new(state);
    let res = run_app(&mut terminal, &mut app);

    ratatui::restore();
    crossterm::execute!(std::io::stdout(), crossterm::terminal::LeaveAlternateScreen)?;
    crossterm::terminal::disable_raw_mode()?;

    res
}

fn run_app(
    terminal: &mut ratatui::Terminal<ratatui::prelude::CrosstermBackend<std::io::Stdout>>,
    app: &mut App,
) -> anyhow::Result<()> {
    loop {
        if app.state.shutdown.load(Ordering::SeqCst) {
            break;
        }

        terminal.draw(|f| crate::console::ui::render(f, app))?;

        let poll_interval = app.state.config.read().unwrap().console.ui_poll_interval_ms;
        if !crossterm::event::poll(std::time::Duration::from_millis(poll_interval))? {
            continue;
        }

        if let crossterm::event::Event::Key(key) = crossterm::event::read()? {
            if !app.handle_key(key) {
                break;
            }
        }
    }

    Ok(())
}
