-- =====================================================================
--  Visite Guidate - schema del database
--  Compatibile con MySQL 8 e con H2 (modalita' MySQL, usato di default).
--  Viene eseguito a ogni avvio: tutte le istruzioni sono idempotenti.
-- =====================================================================

CREATE TABLE IF NOT EXISTS parametro (
    chiave VARCHAR(64)  NOT NULL,
    valore VARCHAR(255) NOT NULL,
    CONSTRAINT pk_parametro PRIMARY KEY (chiave)
);

CREATE TABLE IF NOT EXISTS utente (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    username        VARCHAR(30)  NOT NULL,
    password_hash   VARCHAR(200) NOT NULL,
    ruolo           VARCHAR(20)  NOT NULL,
    attivo          BOOLEAN      NOT NULL,
    cambio_password BOOLEAN      NOT NULL,
    CONSTRAINT pk_utente PRIMARY KEY (id),
    CONSTRAINT uq_utente_username UNIQUE (username),
    CONSTRAINT ck_utente_ruolo CHECK (ruolo IN ('CONFIGURATORE', 'VOLONTARIO', 'FRUITORE'))
);

CREATE TABLE IF NOT EXISTS ambito_territoriale (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    provincia VARCHAR(100) NOT NULL,
    CONSTRAINT pk_ambito_territoriale PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS comune (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    ambito_id BIGINT       NOT NULL,
    nome      VARCHAR(100) NOT NULL,
    cap       CHAR(5)      NOT NULL,
    CONSTRAINT pk_comune PRIMARY KEY (id),
    CONSTRAINT uq_comune_nome UNIQUE (ambito_id, nome),
    CONSTRAINT fk_comune_ambito FOREIGN KEY (ambito_id) REFERENCES ambito_territoriale (id)
);

CREATE TABLE IF NOT EXISTS luogo (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    nome        VARCHAR(100)  NOT NULL,
    descrizione VARCHAR(1000) NOT NULL,
    tipo_strada VARCHAR(20)   NOT NULL,
    nome_strada VARCHAR(100)  NOT NULL,
    civico      VARCHAR(10)   NOT NULL,
    comune_id   BIGINT        NOT NULL,
    attivo      BOOLEAN       NOT NULL,
    CONSTRAINT pk_luogo PRIMARY KEY (id),
    CONSTRAINT fk_luogo_comune FOREIGN KEY (comune_id) REFERENCES comune (id)
);

CREATE TABLE IF NOT EXISTS tipo_visita (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    luogo_id         BIGINT        NOT NULL,
    titolo           VARCHAR(100)  NOT NULL,
    descrizione      VARCHAR(1000) NOT NULL,
    punto_incontro   VARCHAR(255)  NOT NULL,
    inizio_giorno    INT           NOT NULL,
    inizio_mese      INT           NOT NULL,
    fine_giorno      INT           NOT NULL,
    fine_mese        INT           NOT NULL,
    ora_inizio       TIME          NOT NULL,
    durata_minuti    INT           NOT NULL,
    biglietto        BOOLEAN       NOT NULL,
    min_partecipanti INT           NOT NULL,
    max_partecipanti INT           NOT NULL,
    attivo           BOOLEAN       NOT NULL,
    CONSTRAINT pk_tipo_visita PRIMARY KEY (id),
    CONSTRAINT fk_tipo_visita_luogo FOREIGN KEY (luogo_id) REFERENCES luogo (id),
    CONSTRAINT ck_tipo_visita_partecipanti CHECK (min_partecipanti >= 1 AND max_partecipanti >= min_partecipanti),
    CONSTRAINT ck_tipo_visita_durata CHECK (durata_minuti > 0)
);

CREATE TABLE IF NOT EXISTS tipo_visita_giorno (
    tipo_visita_id BIGINT      NOT NULL,
    giorno         VARCHAR(10) NOT NULL,
    CONSTRAINT pk_tipo_visita_giorno PRIMARY KEY (tipo_visita_id, giorno),
    CONSTRAINT fk_tipo_visita_giorno_tipo FOREIGN KEY (tipo_visita_id) REFERENCES tipo_visita (id)
);

CREATE TABLE IF NOT EXISTS tipo_visita_volontario (
    tipo_visita_id BIGINT NOT NULL,
    volontario_id  BIGINT NOT NULL,
    CONSTRAINT pk_tipo_visita_volontario PRIMARY KEY (tipo_visita_id, volontario_id),
    CONSTRAINT fk_tipo_visita_volontario_tipo FOREIGN KEY (tipo_visita_id) REFERENCES tipo_visita (id),
    CONSTRAINT fk_tipo_visita_volontario_utente FOREIGN KEY (volontario_id) REFERENCES utente (id)
);

CREATE TABLE IF NOT EXISTS data_preclusa (
    data DATE NOT NULL,
    CONSTRAINT pk_data_preclusa PRIMARY KEY (data)
);

CREATE TABLE IF NOT EXISTS disponibilita (
    volontario_id BIGINT NOT NULL,
    data          DATE   NOT NULL,
    CONSTRAINT pk_disponibilita PRIMARY KEY (volontario_id, data),
    CONSTRAINT fk_disponibilita_volontario FOREIGN KEY (volontario_id) REFERENCES utente (id)
);

CREATE TABLE IF NOT EXISTS visita (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    tipo_visita_id BIGINT      NOT NULL,
    data           DATE        NOT NULL,
    volontario_id  BIGINT      NOT NULL,
    stato          VARCHAR(20) NOT NULL,
    CONSTRAINT pk_visita PRIMARY KEY (id),
    CONSTRAINT uq_visita_tipo_data UNIQUE (tipo_visita_id, data),
    CONSTRAINT fk_visita_tipo FOREIGN KEY (tipo_visita_id) REFERENCES tipo_visita (id),
    CONSTRAINT fk_visita_volontario FOREIGN KEY (volontario_id) REFERENCES utente (id),
    CONSTRAINT ck_visita_stato CHECK (stato IN ('PROPOSTA', 'COMPLETA', 'CONFERMATA', 'CANCELLATA', 'EFFETTUATA'))
);

CREATE TABLE IF NOT EXISTS iscrizione (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    codice         VARCHAR(16) NOT NULL,
    visita_id      BIGINT      NOT NULL,
    fruitore_id    BIGINT      NOT NULL,
    numero_persone INT         NOT NULL,
    CONSTRAINT pk_iscrizione PRIMARY KEY (id),
    CONSTRAINT uq_iscrizione_codice UNIQUE (codice),
    CONSTRAINT uq_iscrizione_visita_fruitore UNIQUE (visita_id, fruitore_id),
    CONSTRAINT fk_iscrizione_visita FOREIGN KEY (visita_id) REFERENCES visita (id),
    CONSTRAINT fk_iscrizione_fruitore FOREIGN KEY (fruitore_id) REFERENCES utente (id),
    CONSTRAINT ck_iscrizione_persone CHECK (numero_persone >= 1)
);
