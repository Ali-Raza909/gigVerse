CREATE TABLE universities (
  university_id  VARCHAR2(20)  PRIMARY KEY,
  name           VARCHAR2(120) NOT NULL,
  email_domain   VARCHAR2(80)  NOT NULL UNIQUE
);

CREATE TABLE students (
  user_id                 VARCHAR2(36)  PRIMARY KEY,
  university_id           VARCHAR2(20)  NOT NULL REFERENCES universities (university_id),
  name                    VARCHAR2(100) NOT NULL,
  university_email        VARCHAR2(120) NOT NULL,
  university_roll_no      VARCHAR2(30)  NOT NULL,
  program                 VARCHAR2(80)  NOT NULL,
  password_hash           VARCHAR2(100) NOT NULL,
  status                  VARCHAR2(12)  DEFAULT 'VERIFIED' NOT NULL CHECK (status IN ('VERIFIED','INACTIVE')),
  enrollment_valid_until  DATE          NOT NULL,
  created_at              TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT uq_students_email UNIQUE (university_email),
  CONSTRAINT uq_students_roll  UNIQUE (university_id, university_roll_no)
);

CREATE TABLE client_profiles (
  user_id            VARCHAR2(36) PRIMARY KEY REFERENCES students (user_id) ON DELETE CASCADE,
  average_rating     NUMBER(3,2)  DEFAULT 0 NOT NULL,
  rating_count       NUMBER(6)    DEFAULT 0 NOT NULL,
  cancellation_count NUMBER(6)    DEFAULT 0 NOT NULL
);

CREATE TABLE freelancer_profiles (
  user_id        VARCHAR2(36) PRIMARY KEY REFERENCES students (user_id) ON DELETE CASCADE,
  average_rating NUMBER(3,2)  DEFAULT 0 NOT NULL,
  rating_count   NUMBER(6)    DEFAULT 0 NOT NULL
);

CREATE TABLE payout_accounts (
  user_id       VARCHAR2(36) PRIMARY KEY REFERENCES freelancer_profiles (user_id) ON DELETE CASCADE,
  account_ref   VARCHAR2(60)  NOT NULL,
  account_title VARCHAR2(100) NOT NULL,
  provider      VARCHAR2(40)  NOT NULL
);

CREATE TABLE skills (
  skill_id NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name     VARCHAR2(60) NOT NULL UNIQUE
);

CREATE TABLE freelancer_skills (
  user_id  VARCHAR2(36) REFERENCES freelancer_profiles (user_id) ON DELETE CASCADE,
  skill_id NUMBER       REFERENCES skills (skill_id),
  PRIMARY KEY (user_id, skill_id)
);

CREATE TABLE portfolio_items (
  item_id         NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id         VARCHAR2(36)  NOT NULL REFERENCES freelancer_profiles (user_id) ON DELETE CASCADE,
  title           VARCHAR2(100) NOT NULL,
  description     VARCHAR2(1000),
  category        VARCHAR2(60)  NOT NULL,
  link_or_file    VARCHAR2(500) NOT NULL,
  completion_date DATE          NOT NULL
);

CREATE TABLE portfolio_item_skills (
  item_id  NUMBER REFERENCES portfolio_items (item_id) ON DELETE CASCADE,
  skill_id NUMBER REFERENCES skills (skill_id),
  PRIMARY KEY (item_id, skill_id)
);

CREATE TABLE gigs (
  gig_id         NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  client_id      VARCHAR2(36)  NOT NULL REFERENCES client_profiles (user_id),
  university_id  VARCHAR2(20)  NOT NULL REFERENCES universities (university_id),
  title          VARCHAR2(100) NOT NULL,
  description    VARCHAR2(2000) NOT NULL,
  category       VARCHAR2(60)  NOT NULL,
  budget_min     NUMBER(10,2)  NOT NULL CHECK (budget_min > 0),
  budget_max     NUMBER(10,2)  NOT NULL,
  deadline       DATE          NOT NULL,
  posted_date    TIMESTAMP     NOT NULL,
  expiry_date    TIMESTAMP     NOT NULL,
  status         VARCHAR2(12)  NOT NULL CHECK (status IN ('OPEN','IN_PROGRESS','EXPIRED','CANCELLED','COMPLETED')),
  CONSTRAINT ck_gigs_budget CHECK (budget_max >= budget_min)
);

CREATE TABLE gig_skills (
  gig_id   NUMBER REFERENCES gigs (gig_id) ON DELETE CASCADE,
  skill_id NUMBER REFERENCES skills (skill_id),
  PRIMARY KEY (gig_id, skill_id)
);

CREATE TABLE bids (
  bid_id           NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  gig_id           NUMBER       NOT NULL REFERENCES gigs (gig_id) ON DELETE CASCADE,
  freelancer_id    VARCHAR2(36) NOT NULL REFERENCES freelancer_profiles (user_id),
  amount           NUMBER(10,2) NOT NULL CHECK (amount > 0),
  delivery_days    NUMBER(4)    NOT NULL CHECK (delivery_days > 0),
  proposal_message VARCHAR2(1000) NOT NULL,
  status           VARCHAR2(10)  NOT NULL CHECK (status IN ('PENDING','ACCEPTED','REJECTED','EXPIRED')),
  placed_date      TIMESTAMP    NOT NULL,
  CONSTRAINT uq_bid_once UNIQUE (gig_id, freelancer_id)
);

CREATE TABLE contracts (
  contract_id    NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  bid_id         NUMBER       NOT NULL UNIQUE REFERENCES bids (bid_id),
  client_id      VARCHAR2(36) NOT NULL REFERENCES client_profiles (user_id),
  freelancer_id  VARCHAR2(36) NOT NULL REFERENCES freelancer_profiles (user_id),
  agreed_amount  NUMBER(10,2) NOT NULL,
  deadline       DATE         NOT NULL,
  created_date   TIMESTAMP    NOT NULL,
  status         VARCHAR2(20) NOT NULL CHECK (status IN ('PENDING_AGREEMENT','ACTIVE','COMPLETED','CANCELLED'))
);

CREATE TABLE milestones (
  milestone_id NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  contract_id  NUMBER       NOT NULL REFERENCES contracts (contract_id) ON DELETE CASCADE,
  seq_no       NUMBER(2)    NOT NULL,
  title        VARCHAR2(100) NOT NULL,
  description  VARCHAR2(500),
  due_date     DATE         NOT NULL,
  amount       NUMBER(10,2) NOT NULL CHECK (amount > 0),
  status       VARCHAR2(20) NOT NULL CHECK (status IN ('DRAFT','PROPOSED','COUNTER_PROPOSED','AGREED','SUBMITTED','REVISION_REQUESTED','PAID'))
);

CREATE TABLE submissions (
  submission_id NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  milestone_id  NUMBER       NOT NULL REFERENCES milestones (milestone_id) ON DELETE CASCADE,
  deliverable   VARCHAR2(500) NOT NULL,
  notes         VARCHAR2(1000),
  submitted_at  TIMESTAMP    NOT NULL,
  is_late       NUMBER(1)    DEFAULT 0 NOT NULL
);

CREATE TABLE payments (
  payment_id              NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  milestone_id            NUMBER       NOT NULL UNIQUE REFERENCES milestones (milestone_id) ON DELETE CASCADE,
  amount                  NUMBER(10,2) NOT NULL,
  paid_at                 TIMESTAMP    NOT NULL,
  gateway_transaction_ref VARCHAR2(80) NOT NULL,
  status                  VARCHAR2(20) NOT NULL
);

CREATE TABLE reviews (
  review_id     NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  contract_id   NUMBER       NOT NULL REFERENCES contracts (contract_id) ON DELETE CASCADE,
  reviewer_id   VARCHAR2(36) NOT NULL REFERENCES students (user_id),
  reviewee_id   VARCHAR2(36) NOT NULL REFERENCES students (user_id),
  reviewer_role VARCHAR2(10) NOT NULL CHECK (reviewer_role IN ('CLIENT','FREELANCER')),
  rating        NUMBER(1)    NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment_text  VARCHAR2(500),
  created_at    TIMESTAMP    NOT NULL,
  CONSTRAINT uq_review_once UNIQUE (contract_id, reviewer_id)
);

CREATE TABLE uni_enrollment_feed (
  university_id      VARCHAR2(20),
  university_roll_no VARCHAR2(30),
  university_email   VARCHAR2(120),
  semester_end       DATE      NOT NULL,
  enrolled           NUMBER(1) NOT NULL,
  PRIMARY KEY (university_id, university_roll_no)
);

CREATE INDEX ix_gigs_search         ON gigs (status, university_id, expiry_date);
CREATE INDEX ix_gigs_filter         ON gigs (category, budget_min);
CREATE INDEX ix_gigs_client         ON gigs (client_id);
CREATE INDEX ix_gig_skills_skill    ON gig_skills (skill_id);
CREATE INDEX ix_bids_gig_status     ON bids (gig_id, status);
CREATE INDEX ix_bids_freelancer     ON bids (freelancer_id);
CREATE INDEX ix_contracts_client    ON contracts (client_id);
CREATE INDEX ix_contracts_freel     ON contracts (freelancer_id);
CREATE INDEX ix_milestones_contract ON milestones (contract_id);
CREATE INDEX ix_reviews_reviewee    ON reviews (reviewee_id);

CREATE TABLE milestone_checkouts (
  milestone_id NUMBER PRIMARY KEY REFERENCES milestones (milestone_id),
  provider VARCHAR2(30) NOT NULL,
  amount NUMBER(10,2) NOT NULL CHECK (amount > 0),
  tracker VARCHAR2(80) NOT NULL UNIQUE
);
