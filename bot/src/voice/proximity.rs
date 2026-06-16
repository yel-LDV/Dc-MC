#[derive(Debug, Clone)]
pub struct PlayerPosition {
    pub uuid: String,
    pub x: f64,
    pub y: f64,
    pub z: f64,
}

pub fn distance_sq(a: &PlayerPosition, b: &PlayerPosition) -> f64 {
    let dx = a.x - b.x;
    let dy = a.y - b.y;
    let dz = a.z - b.z;
    dx * dx + dy * dy + dz * dz
}

pub fn find_groups(positions: &[PlayerPosition], range: f64) -> Vec<Vec<usize>> {
    let n = positions.len();
    if n == 0 {
        return Vec::new();
    }

    let range_sq = range * range;
    let mut adj: Vec<Vec<usize>> = vec![Vec::new(); n];

    for i in 0..n {
        for j in (i + 1)..n {
            if distance_sq(&positions[i], &positions[j]) <= range_sq {
                adj[i].push(j);
                adj[j].push(i);
            }
        }
    }

    let mut visited = vec![false; n];
    let mut groups = Vec::new();

    for i in 0..n {
        if !visited[i] {
            let mut group = Vec::new();
            let mut stack = vec![i];
            while let Some(idx) = stack.pop() {
                if visited[idx] {
                    continue;
                }
                visited[idx] = true;
                group.push(idx);
                for &neighbor in &adj[idx] {
                    if !visited[neighbor] {
                        stack.push(neighbor);
                    }
                }
            }
            groups.push(group);
        }
    }

    groups
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_distance_sq() {
        let a = PlayerPosition { uuid: "a".into(), x: 0.0, y: 0.0, z: 0.0 };
        let b = PlayerPosition { uuid: "b".into(), x: 10.0, y: 0.0, z: 0.0 };
        assert_eq!(distance_sq(&a, &b), 100.0);
    }

    #[test]
    fn test_find_groups_two_close() {
        let positions = vec![
            PlayerPosition { uuid: "a".into(), x: 0.0, y: 0.0, z: 0.0 },
            PlayerPosition { uuid: "b".into(), x: 5.0, y: 0.0, z: 0.0 },
        ];
        let groups = find_groups(&positions, 10.0);
        assert_eq!(groups.len(), 1);
        assert_eq!(groups[0].len(), 2);
    }

    #[test]
    fn test_find_groups_two_far() {
        let positions = vec![
            PlayerPosition { uuid: "a".into(), x: 0.0, y: 0.0, z: 0.0 },
            PlayerPosition { uuid: "b".into(), x: 50.0, y: 0.0, z: 0.0 },
        ];
        let groups = find_groups(&positions, 10.0);
        assert_eq!(groups.len(), 2);
        assert_eq!(groups[0].len(), 1);
        assert_eq!(groups[1].len(), 1);
    }
}
