use ratatui::{
    Frame,
    layout::{Constraint, Direction, Layout, Rect},
    style::{Color, Modifier, Style, Stylize},
    text::{Line, Span},
    widgets::{Block, Borders, List, ListItem, Paragraph, Wrap},
};
use crate::console::app::{App, LogLevel};

pub fn render(f: &mut Frame, app: &App) {
    let chunks = Layout::default()
        .direction(Direction::Horizontal)
        .constraints([Constraint::Percentage(75), Constraint::Percentage(25)])
        .split(f.area());

    let right_chunks = Layout::default()
        .direction(Direction::Vertical)
        .constraints([Constraint::Percentage(80), Constraint::Percentage(20)])
        .split(chunks[1]);

    render_logs(f, chunks[0], app);
    render_status(f, right_chunks[0], app);
    render_input(f, right_chunks[1], app);
}

fn render_logs(f: &mut Frame, area: Rect, app: &App) {
    let logs = app.get_filtered_logs();
    let items: Vec<ListItem> = logs.iter().rev().map(|entry| {
        let local_time = entry.timestamp.with_timezone(&chrono::Local);
        let time_str = local_time.format("%H:%M:%S").to_string();
        let level_style = match entry.level {
            LogLevel::Error => Style::default().fg(Color::Red).add_modifier(Modifier::BOLD),
            LogLevel::Warn => Style::default().fg(Color::Yellow),
            LogLevel::Info => Style::default().fg(Color::White),
            LogLevel::Debug => Style::default().fg(Color::Cyan),
            LogLevel::Trace => Style::default().fg(Color::DarkGray),
        };
        let target_style = Style::default().fg(Color::DarkGray);

        ListItem::new(Line::from(vec![
            Span::styled(format!("{} ", time_str), Style::default().fg(Color::DarkGray)),
            Span::styled(format!("{:5} ", entry.level.as_str()), level_style),
            Span::styled(format!("[{}] ", entry.target), target_style),
            Span::raw(&entry.message),
        ]))
    }).collect();

    let list = List::new(items)
        .block(Block::default().borders(Borders::ALL).title(" Logs "))
        .style(Style::default().fg(Color::White))
        .highlight_symbol("> ");

    f.render_widget(list, area);
}

fn render_status(f: &mut Frame, area: Rect, app: &App) {
    let servers = {
        let conns = app.state.ws_connections.read().unwrap();
        conns.len()
    };
    let players = {
        let vm = app.state.voice_manager.read().unwrap();
        vm.get_all_players().len()
    };
    let channels = {
        let vm = app.state.voice_manager.read().unwrap();
        vm.active_channel_ids.len()
    };
    let lang = {
        let i18n = app.state.i18n.read().unwrap();
        i18n.current_lang().to_string()
    };
    let shutdown = app.state.shutdown.load(std::sync::atomic::Ordering::Relaxed);

    let lines = vec![
        Line::from(vec![
            Span::styled("Status: ", Style::default().fg(Color::Cyan)),
            Span::styled(
                if shutdown { "STOPPING" } else { "RUNNING" },
                Style::default().fg(if shutdown { Color::Red } else { Color::Green })
                    .add_modifier(Modifier::BOLD),
            ),
        ]),
        Line::from(""),
        Line::from(vec![
            Span::styled("Servers:", Style::default().fg(Color::Cyan)),
            Span::raw(format!(" {}", servers)),
        ]),
        Line::from(vec![
            Span::styled("Players:", Style::default().fg(Color::Cyan)),
            Span::raw(format!(" {}", players)),
        ]),
        Line::from(vec![
            Span::styled("Voice Channels:", Style::default().fg(Color::Cyan)),
            Span::raw(format!(" {}", channels)),
        ]),
        Line::from(vec![
            Span::styled("Language:", Style::default().fg(Color::Cyan)),
            Span::raw(format!(" {}", lang)),
        ]),
    ];

    let block = Block::default().borders(Borders::ALL).title(" Status ");
    let paragraph = Paragraph::new(lines).block(block).wrap(Wrap { trim: false });
    f.render_widget(paragraph, area);
}

fn render_input(f: &mut Frame, area: Rect, app: &App) {
    let input_text = if app.input.is_empty() && app.suggestions.is_empty() {
        Span::raw("Type a command...")
            .fg(Color::DarkGray)
    } else {
        Span::raw(&app.input).fg(Color::White)
    };

    let mut lines = vec![Line::from(input_text)];

    if !app.suggestions.is_empty() {
        lines.push(Line::from(""));
        lines.push(Line::from(
            Span::styled("Suggestions:", Style::default().fg(Color::DarkGray)),
        ));
        for s in app.suggestions.iter().take(5) {
            lines.push(Line::from(
                Span::styled(format!(" {}", s), Style::default().fg(Color::Yellow)),
            ));
        }
    }

    let block = Block::default().borders(Borders::ALL).title(" Command ");
    let paragraph = Paragraph::new(lines)
        .block(block)
        .style(Style::default().fg(Color::White));

    f.render_widget(paragraph, area);

    if !app.input.is_empty() {
        let cursor_x = area.x + 1 + (app.input.len() as u16).min(area.width.saturating_sub(2));
        let cursor_y = area.y + 1;
        f.set_cursor_position(ratatui::prelude::Position::new(cursor_x, cursor_y));
    }
}
