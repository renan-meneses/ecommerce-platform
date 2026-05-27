CREATE TABLE outbox_events (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(255) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    aggregate_id VARCHAR(100),
    correlation_id VARCHAR(255),
    payload TEXT NOT NULL,
    topic VARCHAR(255) NOT NULL,
    version INTEGER NOT NULL DEFAULT 1,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    published_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_outbox_events_published ON outbox_events(published);
CREATE INDEX idx_outbox_events_created ON outbox_events(created_at);
CREATE INDEX idx_outbox_events_event_id ON outbox_events(event_id);
