import uuid
from sqlalchemy import Column, Integer, String, Float, DateTime, ForeignKey, Boolean, Text, BigInteger, Index
from sqlalchemy.orm import relationship
from sqlalchemy.sql import func
from sqlalchemy.dialects.postgresql import UUID, JSONB
from .database import Base

class User(Base):
    __tablename__ = "users"
    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    email = Column(String, unique=True, index=True, nullable=False)
    hashed_password = Column(String, nullable=False)
    full_name = Column(String, nullable=True)
    created_at = Column(DateTime(timezone=True), server_default=func.now())
    settings = Column(JSONB, nullable=True, default={
        "monitoring_interval": 30,
        "voltage_threshold_high": 4500,
        "voltage_threshold_low": 3300,
        "temperature_threshold": 450,
        "notifications_enabled": True,
        "critical_only": False
    })

    devices = relationship("Device", back_populates="owner", lazy="selectin", cascade="all, delete-orphan")


class Device(Base):
    __tablename__ = "devices"
    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    user_id = Column(UUID(as_uuid=True), ForeignKey("users.id", ondelete="CASCADE"), nullable=False)

    device_name = Column(String, nullable=False)
    manufacturer = Column(String)
    model = Column(String)
    android_version = Column(String)
    device_unique_id = Column(String, unique=True, index=True, nullable=False)
    is_active = Column(Boolean, default=True)
    created_at = Column(DateTime(timezone=True), server_default=func.now())
    last_seen = Column(DateTime(timezone=True), onupdate=func.now())

    last_voltage = Column(Integer, nullable=True)
    last_temperature = Column(Integer, nullable=True)
    last_level = Column(Integer, nullable=True)
    last_log_timestamp = Column(DateTime(timezone=True), nullable=True)
    # ---------------------------------------------------------------------

    battery_capacity_mah = Column(Integer, nullable=True)
    initial_health = Column(String, default="GOOD")

    owner = relationship("User", back_populates="devices")
    anomalies = relationship("Anomaly", back_populates="device", cascade="all, delete-orphan")


class Anomaly(Base):
    __tablename__ = "anomalies"
    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    device_id = Column(UUID(as_uuid=True), ForeignKey("devices.id", ondelete="CASCADE"), nullable=False)
    detected_at = Column(DateTime(timezone=True), server_default=func.now(), nullable=False)

    anomaly_type = Column(String, nullable=False)
    severity = Column(String, nullable=False)
    voltage_value = Column(Integer, nullable=True)
    temperature_value = Column(Integer, nullable=True)
    level_value = Column(Integer, nullable=True)
    description = Column(Text, nullable=True)
    is_resolved = Column(Boolean, default=False)
    resolved_at = Column(DateTime(timezone=True), nullable=True)
    metadata_info = Column("metadata", JSONB, nullable=True)

    device = relationship("Device", back_populates="anomalies")

    __table_args__ = (
        Index('idx_device_detected', 'device_id', 'detected_at'),
        Index('idx_severity', 'severity'),
    )


class FCMToken(Base):
    __tablename__ = "fcm_tokens"
    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    user_id = Column(UUID(as_uuid=True), ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    device_id = Column(UUID(as_uuid=True), ForeignKey("devices.id", ondelete="CASCADE"), nullable=True)
    token = Column(String, unique=True, nullable=False)
    platform = Column(String, nullable=False)
    created_at = Column(DateTime(timezone=True), server_default=func.now())
    updated_at = Column(DateTime(timezone=True), onupdate=func.now())
    is_active = Column(Boolean, default=True)