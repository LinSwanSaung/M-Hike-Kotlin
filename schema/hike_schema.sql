-- M-Hike Database Schema
-- SQLite database for storing hikes, observations, and spots
-- This schema reflects the unified data model used in both Kotlin (Room) and React Native (Expo SQLite) implementations

-- Create hikes table
CREATE TABLE hikes (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    location TEXT NOT NULL,
    date_iso TEXT NOT NULL,
    parking INTEGER NOT NULL, -- 0 = No, 1 = Yes
    length_km REAL NOT NULL,
    difficulty TEXT NOT NULL, -- Easy, Medium, Hard
    description TEXT,
    terrain_type TEXT,
    estimated_duration TEXT,
    photo_uri TEXT,
    rating REAL NOT NULL DEFAULT 0, -- 0.0 to 5.0 stars
    dest_lat REAL, -- Destination latitude for navigation
    dest_lng REAL, -- Destination longitude for navigation
    
    -- GPS tracking fields
    start_time_iso TEXT, -- ISO timestamp when hike tracking started
    end_time_iso TEXT, -- ISO timestamp when hike tracking ended
    tracked_distance REAL, -- Distance tracked in kilometers
    tracked_duration INTEGER, -- Duration tracked in seconds
    is_tracked INTEGER NOT NULL DEFAULT 0, -- 0 = false, 1 = true (Boolean stored as INTEGER)
    
    -- Manual logbook fields (for completed hikes)
    weather TEXT,
    trail_conditions TEXT,
    companions TEXT,
    elevation_gain REAL, -- Elevation gain in meters
    notes TEXT
);

-- Create observations table
CREATE TABLE observations (
    id TEXT PRIMARY KEY,
    hike_id TEXT NOT NULL,
    text TEXT NOT NULL,
    timestamp_iso TEXT NOT NULL,
    comments TEXT,
    photo_path TEXT, -- Path to observation photo
    FOREIGN KEY (hike_id) REFERENCES hikes (id) ON DELETE CASCADE
);

-- Create spots table (saved locations from map picker)
CREATE TABLE spots (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    note TEXT,
    lat REAL NOT NULL,
    lng REAL NOT NULL,
    photo_path TEXT, -- Path to spot photo
    created_iso TEXT NOT NULL -- ISO timestamp when spot was created
);

-- Create indexes for better query performance
CREATE INDEX idx_hikes_date ON hikes(date_iso);
CREATE INDEX idx_hikes_difficulty ON hikes(difficulty);
CREATE INDEX idx_hikes_location ON hikes(location);
CREATE INDEX idx_hikes_name ON hikes(name);
CREATE INDEX idx_hikes_is_tracked ON hikes(is_tracked);
CREATE INDEX idx_observations_hike_id ON observations(hike_id);
CREATE INDEX idx_observations_timestamp ON observations(timestamp_iso);

-- Sample data insertion commands (for reference)
/*
INSERT INTO hikes (id, name, location, date_iso, parking, length_km, difficulty, description, terrain_type, estimated_duration) VALUES
('hike-1', 'Sunset Ridge Trail', 'Blue Mountains, NSW', '2024-10-15', 1, 8.5, 'Medium', 'A beautiful trail offering stunning sunset views from the ridge.', 'Rocky and bushland', '3-4 hours'),
('hike-2', 'Waterfall Creek Walk', 'Royal National Park, NSW', '2024-09-22', 1, 4.2, 'Easy', 'A gentle walk following the creek to a spectacular waterfall.', 'Creek side path', '2 hours'),
('hike-3', 'Mount Challenge Summit', 'Grampians, VIC', '2024-08-10', 0, 12.3, 'Hard', 'A challenging ascent to the highest peak in the region.', 'Steep rocky terrain', '6-8 hours');

INSERT INTO observations (id, hike_id, text, timestamp_iso, comments) VALUES
('obs-1', 'hike-1', 'Beautiful wildflowers in bloom', '2024-10-15T14:30:00', 'Perfect weather for photography'),
('obs-2', 'hike-2', 'Water level quite high after recent rain', '2024-09-22T10:15:00', 'Waterfall was spectacular'),
('obs-3', 'hike-3', 'Spotted several native birds near summit', '2024-08-10T16:45:00', 'Clear visibility across the valley');
*/
