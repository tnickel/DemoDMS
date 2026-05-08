-- V5__add_folder_instructions.sql
-- Fügt das Feld ai_instructions zur folders Tabelle hinzu, damit die KI weiß, welche Dokumente dort hineingehören.

ALTER TABLE folders
ADD COLUMN ai_instructions TEXT;
